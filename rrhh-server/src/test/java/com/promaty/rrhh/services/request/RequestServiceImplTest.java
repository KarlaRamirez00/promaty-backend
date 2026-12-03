package com.promaty.rrhh.services.request;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import com.promaty.rrhh.dto.request.ContractPendingDataResolvedDto;
import com.promaty.rrhh.dto.request.CreateRequestDto;
import com.promaty.rrhh.dto.request.DecideRequestDto;
import com.promaty.rrhh.services.request.business.validation.RequestSyncRetryValidation;
import com.promaty.rrhh.dto.request.RetrySyncResultDto;
import com.promaty.rrhh.dto.request.RequestCountersDto;
import com.promaty.rrhh.dto.request.RequestDetailDto;
import com.promaty.rrhh.dto.request.RequestFilterParams;
import com.promaty.rrhh.dto.request.RequestListDto;
import com.promaty.rrhh.dto.request.TerminationPendingDataResolvedDto;
import com.promaty.rrhh.entity.Approval;
import com.promaty.rrhh.entity.ApprovalDecision;
import com.promaty.rrhh.entity.ApprovalLevel;
import com.promaty.rrhh.entity.IdentificationType;
import com.promaty.rrhh.entity.PlatformStatus;
import com.promaty.rrhh.entity.Project;
import com.promaty.rrhh.entity.Request;
import com.promaty.rrhh.entity.RequestAction;
import com.promaty.rrhh.entity.RequestEntityType;
import com.promaty.rrhh.exception.BusinessValidationException;
import com.promaty.rrhh.exception.ResourceNotFoundException;
import com.promaty.rrhh.repository.AnnexRepository;
import com.promaty.rrhh.repository.ApprovalRepository;
import com.promaty.rrhh.repository.ContractRepository;
import com.promaty.rrhh.repository.RequestRejectionReasonRepository;
import com.promaty.rrhh.repository.RequestRepository;
import com.promaty.rrhh.repository.TerminationRepository;
import com.promaty.rrhh.repository.projection.RequestStaffDataProjection;
import com.promaty.rrhh.repository.projection.RequesterOptionProjection;
import com.promaty.rrhh.dto.request.RequesterOptionDto;
import com.promaty.security.JwtPrincipal;
import com.promaty.rrhh.services.request.business.builder.CreateRequestBuilder;
import com.promaty.rrhh.services.request.business.builder.RequestRelationsResolver;
import com.promaty.rrhh.services.request.business.mapper.ContractPendingDataResolver;
import com.promaty.rrhh.services.request.business.mapper.TerminationPendingDataResolver;
import com.promaty.rrhh.services.request.business.validation.RequestDecisionValidation;
import com.promaty.rrhh.services.request.business.validation.RequestValidation;
import com.promaty.rrhh.services.request.handler.RequestHandler;
import com.promaty.rrhh.services.request.handler.RequestHandlerRegistry;
import com.promaty.rrhh.services.shared.RequestApprovalActionsResolver;
import com.promaty.rrhh.services.shared.attachment.AttachmentOwner;
import com.promaty.rrhh.services.shared.attachment.AttachmentService;
import com.promaty.rrhh.services.contract.business.ContractAttachmentRules;
import com.promaty.rrhh.dto.request.CreatedRequestDto;
import com.promaty.rrhh.entity.AttachmentEntityType;
import org.springframework.web.multipart.MultipartFile;

@ExtendWith(MockitoExtension.class)
class RequestServiceImplTest {

	@Mock
	private RequestRepository requestRepository;
	@Mock
	private ApprovalRepository approvalRepository;
	@Mock
	private RequestRejectionReasonRepository requestRejectionReasonRepository;
	@Mock
	private ContractRepository contractRepository;
	@Mock
	private TerminationRepository terminationRepository;
	@Mock
	private AnnexRepository annexRepository;
	@Mock
	private RequestValidation requestValidation;
	@Mock
	private RequestDecisionValidation requestDecisionValidation;
	@Mock
	private CreateRequestBuilder createRequestBuilder;
	@Mock
	private RequestRelationsResolver relationsResolver;
	@Mock
	private RequestHandlerRegistry handlerRegistry;
	@Mock
	private RequestHandler contractRequestHandler;
	@Mock
	private ContractPendingDataResolver contractPendingDataResolver;
	@Mock
	private TerminationPendingDataResolver terminationPendingDataResolver;
	@Spy
	private RequestApprovalActionsResolver actionsResolver = new RequestApprovalActionsResolver();
	@Mock
	private AttachmentService attachmentService;
	@Mock
	private RequestSyncRetryValidation requestSyncRetryValidation;

	@AfterEach
	void limpiarContextoDeSeguridad() {
		SecurityContextHolder.clearContext();
	}

	@InjectMocks
	private RequestServiceImpl requestService;

	@Test
	void createRequest_validaArmaCreaLaEntidadGuardaYSincronizaAdjuntos_retornaAmbosIds() {
		CreateRequestDto dto = new CreateRequestDto();
		dto.setEntityType(RequestEntityType.CONTRACT);
		List<MultipartFile> files = List.of();
		Request request = new Request();
		request.setEntityType(RequestEntityType.CONTRACT);
		Request guardado = new Request();
		guardado.setId(10L);

		when(createRequestBuilder.build(dto)).thenReturn(request);
		when(handlerRegistry.get(RequestEntityType.CONTRACT)).thenReturn(contractRequestHandler);
		when(contractRequestHandler.create(request)).thenReturn(77L);
		when(requestRepository.save(request)).thenReturn(guardado);
		when(contractRequestHandler.attachmentEntityType()).thenReturn(AttachmentEntityType.CONTRACT);
		when(contractRequestHandler.attachmentRules(77L)).thenReturn(ContractAttachmentRules.rules());

		CreatedRequestDto creado = requestService.createRequest(dto, files);

		assertThat(creado.getRequestId()).isEqualTo(10L);
		assertThat(creado.getEntityId()).isEqualTo(77L);
		assertThat(request.getEntityId()).isEqualTo(77L);
		verify(requestValidation).validateCreate(dto);
		verify(attachmentService).sync(
			new AttachmentOwner(AttachmentEntityType.CONTRACT, 77L), ContractAttachmentRules.rules(), List.of(), files
		);
	}

	@Test
	void createRequest_siFaltanAdjuntos_propagaElErrorParaRevertirTodo() {
		CreateRequestDto dto = new CreateRequestDto();
		dto.setEntityType(RequestEntityType.CONTRACT);
		Request request = new Request();
		request.setEntityType(RequestEntityType.CONTRACT);
		Request guardado = new Request();
		guardado.setId(10L);
		when(createRequestBuilder.build(dto)).thenReturn(request);
		when(handlerRegistry.get(RequestEntityType.CONTRACT)).thenReturn(contractRequestHandler);
		when(contractRequestHandler.create(request)).thenReturn(77L);
		when(requestRepository.save(request)).thenReturn(guardado);
		when(contractRequestHandler.attachmentEntityType()).thenReturn(AttachmentEntityType.CONTRACT);
		when(contractRequestHandler.attachmentRules(77L)).thenReturn(ContractAttachmentRules.rules());
		doThrow(new BusinessValidationException("x", Map.of("attachments", "Falta adjuntar: Certificado de AFP.")))
			.when(attachmentService).sync(any(), any(), any(), any());

		assertThatThrownBy(() -> requestService.createRequest(dto, List.of()))
			.isInstanceOf(BusinessValidationException.class);
	}

	@Test
	void decideRequest_aprobarEnPendingApproval_avanzaAPendingValidationYAplicaDecisionEnHandler() {
		Request request = requestConId(1L, RequestEntityType.CONTRACT);
		request.setEntityId(200L);
		DecideRequestDto dto = decisionAprobada();
		when(requestRepository.findOne(any(Specification.class))).thenReturn(Optional.of(request));
		when(requestDecisionValidation.validateDecision(request, dto)).thenReturn(ApprovalLevel.PROJECT_MANAGER);
		PlatformStatus pendingValidation = statusConCodigo("PENDING_VALIDATION");
		when(relationsResolver.resolveNextStatus(ApprovalLevel.PROJECT_MANAGER, ApprovalDecision.APPROVED))
			.thenReturn(pendingValidation);
		when(handlerRegistry.get(RequestEntityType.CONTRACT)).thenReturn(contractRequestHandler);

		requestService.decideRequest(1L, dto);

		assertThat(request.getStatus()).isEqualTo(pendingValidation);
		verify(contractRequestHandler).applyDecision(request, ApprovalLevel.PROJECT_MANAGER, ApprovalDecision.APPROVED);
		verify(approvalRepository).save(any());
		verify(requestRepository).save(request);
	}

	@Test
	void retrySync_validaReintentaGuardaYRetornaSincronizadoSinMotivo() {
		Request request = requestConId(1L, RequestEntityType.CONTRACT);
		request.recordSyncFailure("Rex+ no respondió.");
		when(requestRepository.findOne(any(Specification.class))).thenReturn(Optional.of(request));
		when(handlerRegistry.get(RequestEntityType.CONTRACT)).thenReturn(contractRequestHandler);
		doAnswer(invocation -> {
			request.clearSyncFailure();
			return null;
		}).when(contractRequestHandler).retrySync(request);

		RetrySyncResultDto resultado = requestService.retrySync(1L);

		InOrder orden = inOrder(requestSyncRetryValidation, contractRequestHandler, requestRepository);
		orden.verify(requestSyncRetryValidation).validate(request, contractRequestHandler);
		orden.verify(contractRequestHandler).retrySync(request);
		orden.verify(requestRepository).save(request);
		assertThat(resultado.isSynced()).isTrue();
		assertThat(resultado.getSyncErrorMessage()).isNull();
	}

	@Test
	void retrySync_siVuelveAFallar_retornaNoSincronizadoConElMotivoNuevo() {
		Request request = requestConId(1L, RequestEntityType.CONTRACT);
		when(requestRepository.findOne(any(Specification.class))).thenReturn(Optional.of(request));
		when(handlerRegistry.get(RequestEntityType.CONTRACT)).thenReturn(contractRequestHandler);
		doAnswer(invocation -> {
			request.recordSyncFailure("El RUT no existe en Rex+.");
			return null;
		}).when(contractRequestHandler).retrySync(request);

		RetrySyncResultDto resultado = requestService.retrySync(1L);

		assertThat(resultado.isSynced()).isFalse();
		assertThat(resultado.getSyncErrorMessage()).isEqualTo("El RUT no existe en Rex+.");
	}

	@Test
	void retrySync_validacionRechaza_noReintentaNiGuarda() {
		Request request = requestConId(1L, RequestEntityType.CONTRACT);
		when(requestRepository.findOne(any(Specification.class))).thenReturn(Optional.of(request));
		when(handlerRegistry.get(RequestEntityType.CONTRACT)).thenReturn(contractRequestHandler);
		doThrow(new AccessDeniedException("sin permiso"))
			.when(requestSyncRetryValidation).validate(request, contractRequestHandler);

		assertThatThrownBy(() -> requestService.retrySync(1L))
			.isInstanceOf(AccessDeniedException.class);

		verify(contractRequestHandler, never()).retrySync(any());
		verify(requestRepository, never()).save(any());
	}

	@Test
	void decideRequest_aprobarEnPendingValidation_invocaHandlerConNivelHr() {
		Request request = requestConId(2L, RequestEntityType.CONTRACT);
		request.setEntityId(201L);
		DecideRequestDto dto = decisionAprobada();
		when(requestRepository.findOne(any(Specification.class))).thenReturn(Optional.of(request));
		when(requestDecisionValidation.validateDecision(request, dto)).thenReturn(ApprovalLevel.HR);
		PlatformStatus approved = statusConCodigo("APPROVED");
		when(relationsResolver.resolveNextStatus(ApprovalLevel.HR, ApprovalDecision.APPROVED)).thenReturn(approved);
		when(handlerRegistry.get(RequestEntityType.CONTRACT)).thenReturn(contractRequestHandler);

		requestService.decideRequest(2L, dto);

		assertThat(request.getStatus()).isEqualTo(approved);
		verify(contractRequestHandler).applyDecision(request, ApprovalLevel.HR, ApprovalDecision.APPROVED);
	}

	@Test
	void decideRequest_rechazar_invocaHandlerConDecisionRejected() {
		Request request = requestConId(3L, RequestEntityType.CONTRACT);
		request.setEntityId(202L);
		DecideRequestDto dto = new DecideRequestDto();
		dto.setDecision(ApprovalDecision.REJECTED);
		dto.setRejectionReasonId(1L);
		when(requestRepository.findOne(any(Specification.class))).thenReturn(Optional.of(request));
		when(requestDecisionValidation.validateDecision(request, dto)).thenReturn(ApprovalLevel.PROJECT_MANAGER);
		PlatformStatus rejected = statusConCodigo("REJECTED");
		when(relationsResolver.resolveNextStatus(ApprovalLevel.PROJECT_MANAGER, ApprovalDecision.REJECTED))
			.thenReturn(rejected);
		when(handlerRegistry.get(RequestEntityType.CONTRACT)).thenReturn(contractRequestHandler);

		requestService.decideRequest(3L, dto);

		assertThat(request.getStatus()).isEqualTo(rejected);
		verify(contractRequestHandler).applyDecision(request, ApprovalLevel.PROJECT_MANAGER, ApprovalDecision.REJECTED);
	}

	@Test
	void listRequests_retornaPaginaMapeada() {
		Request request = requestConId(4L, RequestEntityType.CONTRACT);
		request.setProject(proyectoConNombre("Edificio Centro"));
		request.setStatus(statusConCodigo("PENDING_APPROVAL"));
		RequestFilterParams filtros = new RequestFilterParams();
		Pageable pageable = PageRequest.of(0, 20);
		when(requestRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(new PageImpl<>(List.of(request)));

		List<RequestListDto> resultado = requestService.listRequests(filtros, pageable).getContent();

		assertThat(resultado).hasSize(1);
		assertThat(resultado.get(0).getId()).isEqualTo(4L);
		assertThat(resultado.get(0).getProjectName()).isEqualTo("Edificio Centro");
	}

	@Test
	void listRequests_conPermisoDeAprobarYStatusPendingApproval_actionsQuedaVacio() {
		autenticarCon("contract.approve");
		Request request = requestConId(6L, RequestEntityType.CONTRACT);
		request.setProject(proyectoConNombre("Edificio Centro"));
		request.setStatus(statusConCodigo("PENDING_APPROVAL"));
		Pageable pageable = PageRequest.of(0, 20);
		when(requestRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(new PageImpl<>(List.of(request)));

		List<RequestListDto> resultado = requestService.listRequests(new RequestFilterParams(), pageable).getContent();

		assertThat(resultado.get(0).getActions()).isEmpty();
	}

	@Test
	void listRequests_conSolicitudDeContrato_resuelveDatosDeStaffEnLote() {
		Request request = requestConId(4L, RequestEntityType.CONTRACT);
		request.setEntityId(50L);
		request.setProject(proyectoConNombre("Edificio Centro"));
		request.setStatus(statusConCodigo("PENDING_APPROVAL"));
		Pageable pageable = PageRequest.of(0, 20);
		when(requestRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(new PageImpl<>(List.of(request)));
		when(contractRepository.findStaffDataByContractIds(List.of(50L)))
			.thenReturn(List.of(staffDataProjection(50L, "Juan", "Perez", "Soto", "12345678-5", "Albañil")));

		RequestListDto dto = requestService.listRequests(new RequestFilterParams(), pageable).getContent().get(0);

		assertThat(dto.getStaffFirstName()).isEqualTo("Juan");
		assertThat(dto.getStaffPaternalLastName()).isEqualTo("Perez");
		assertThat(dto.getStaffMaternalLastName()).isEqualTo("Soto");
		assertThat(dto.getStaffIdentificationNumber()).isEqualTo("12345678-5");
		assertThat(dto.getStaffPosition()).isEqualTo("Albañil");
	}

	@Test
	void listRequests_conSolicitudDeFiniquito_resuelveDatosDeStaffPorTerminationIdNoPorContractId() {
		Request request = requestConId(9L, RequestEntityType.TERMINATION);
		request.setEntityId(7L);
		request.setProject(proyectoConNombre("Edificio Los Alerces"));
		request.setStatus(statusConCodigo("PENDING_APPROVAL"));
		Pageable pageable = PageRequest.of(0, 20);
		when(requestRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(new PageImpl<>(List.of(request)));
		when(terminationRepository.findStaffDataByTerminationIds(List.of(7L)))
			.thenReturn(List.of(staffDataProjection(7L, "Omar", "Ulloa", "Medina", "82648545-0", "Cristaleros")));

		RequestListDto dto = requestService.listRequests(new RequestFilterParams(), pageable).getContent().get(0);

		assertThat(dto.getStaffFirstName()).isEqualTo("Omar");
		assertThat(dto.getStaffPaternalLastName()).isEqualTo("Ulloa");
		assertThat(dto.getStaffMaternalLastName()).isEqualTo("Medina");
		assertThat(dto.getStaffIdentificationNumber()).isEqualTo("82648545-0");
		assertThat(dto.getStaffPosition()).isEqualTo("Cristaleros");
		verify(contractRepository, never()).findStaffDataByContractIds(any());
	}

	@Test
	void listRequests_conSolicitudDeAnexo_resuelveDatosDeStaffPorAnnexId() {
		Request request = requestConId(10L, RequestEntityType.ANNEX);
		request.setEntityId(3L);
		request.setProject(proyectoConNombre("Edificio Los Alerces"));
		request.setStatus(statusConCodigo("PENDING_APPROVAL"));
		Pageable pageable = PageRequest.of(0, 20);
		when(requestRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(new PageImpl<>(List.of(request)));
		when(annexRepository.findStaffDataByAnnexIds(List.of(3L)))
			.thenReturn(List.of(staffDataProjection(3L, "Ana", "Rojas", "Vera", "11111111-1", "Jornal")));

		RequestListDto dto = requestService.listRequests(new RequestFilterParams(), pageable).getContent().get(0);

		assertThat(dto.getStaffFirstName()).isEqualTo("Ana");
		assertThat(dto.getStaffPosition()).isEqualTo("Jornal");
		verify(contractRepository, never()).findStaffDataByContractIds(any());
		verify(terminationRepository, never()).findStaffDataByTerminationIds(any());
	}

	@Test
	void getCounters_delegaEnRepositoryConteoPorStatus() {
		when(requestRepository.count(any(Specification.class))).thenReturn(3L, 5L);

		RequestCountersDto contadores = requestService.getCounters(RequestEntityType.CONTRACT);

		assertThat(contadores.getPendingApproval()).isEqualTo(3L);
		assertThat(contadores.getPendingValidation()).isEqualTo(5L);
	}

	@Test
	void getRequestDetail_conIdExistente_retornaDetalleConHistorialDeApprovals() {
		autenticarCon("contract.read");
		Request request = requestConId(5L, RequestEntityType.CONTRACT);
		request.setProject(proyectoConNombre("Edificio Centro"));
		request.setStatus(statusConCodigo("APPROVED"));
		when(requestRepository.findOne(any(Specification.class))).thenReturn(Optional.of(request));
		when(handlerRegistry.get(RequestEntityType.CONTRACT)).thenReturn(contractRequestHandler);
		when(contractRequestHandler.readPermission()).thenReturn("contract.read");
		Approval approval = new Approval();
		approval.setLevel(ApprovalLevel.PROJECT_MANAGER);
		approval.setDecision(ApprovalDecision.APPROVED);
		when(approvalRepository.findByRequest_IdOrderByCreatedAtAsc(5L)).thenReturn(List.of(approval));

		RequestDetailDto detalle = requestService.getRequestDetail(5L);

		assertThat(detalle.getId()).isEqualTo(5L);
		assertThat(detalle.getApprovals()).hasSize(1);
		assertThat(detalle.getApprovals().get(0).getLevel()).isEqualTo(ApprovalLevel.PROJECT_MANAGER);
	}

	@Test
	void getRequestDetail_entityTypeContract_resuelveContractPendingData() {
		autenticarCon("contract.read");
		Request request = requestConId(6L, RequestEntityType.CONTRACT);
		request.setProject(proyectoConNombre("Edificio Centro"));
		request.setStatus(statusConCodigo("APPROVED"));
		request.setPendingData("{}");
		when(requestRepository.findOne(any(Specification.class))).thenReturn(Optional.of(request));
		when(handlerRegistry.get(RequestEntityType.CONTRACT)).thenReturn(contractRequestHandler);
		when(contractRequestHandler.readPermission()).thenReturn("contract.read");
		when(approvalRepository.findByRequest_IdOrderByCreatedAtAsc(6L)).thenReturn(List.of());
		ContractPendingDataResolvedDto resuelto = mock(ContractPendingDataResolvedDto.class);
		when(contractPendingDataResolver.resolve("{}")).thenReturn(resuelto);

		RequestDetailDto detalle = requestService.getRequestDetail(6L);

		assertThat(detalle.getContractPendingData()).isEqualTo(resuelto);
	}

	@Test
	void getRequestDetail_entityTypeTermination_resuelveTerminationPendingData() {
		autenticarCon("termination.read");
		Request request = requestConId(8L, RequestEntityType.TERMINATION);
		request.setProject(proyectoConNombre("Edificio Centro"));
		request.setStatus(statusConCodigo("APPROVED"));
		request.setPendingData("{}");
		when(requestRepository.findOne(any(Specification.class))).thenReturn(Optional.of(request));
		when(handlerRegistry.get(RequestEntityType.TERMINATION)).thenReturn(contractRequestHandler);
		when(contractRequestHandler.readPermission()).thenReturn("termination.read");
		when(approvalRepository.findByRequest_IdOrderByCreatedAtAsc(8L)).thenReturn(List.of());
		TerminationPendingDataResolvedDto resuelto = mock(TerminationPendingDataResolvedDto.class);
		when(terminationPendingDataResolver.resolve("{}")).thenReturn(resuelto);

		RequestDetailDto detalle = requestService.getRequestDetail(8L);

		assertThat(detalle.getTerminationPendingData()).isEqualTo(resuelto);
	}

	@Test
	void getRequestDetail_conIdInexistente_lanzaResourceNotFound() {
		when(requestRepository.findOne(any(Specification.class))).thenReturn(Optional.empty());

		assertThatThrownBy(() -> requestService.getRequestDetail(99L))
			.isInstanceOf(ResourceNotFoundException.class);
	}

	@Test
	void getRequestDetail_conPermisoDeOtroEntityType_lanzaAccessDenied() {
		autenticarCon("termination.read");
		Request request = requestConId(7L, RequestEntityType.CONTRACT);
		request.setStatus(statusConCodigo("APPROVED"));
		when(requestRepository.findOne(any(Specification.class))).thenReturn(Optional.of(request));
		when(handlerRegistry.get(RequestEntityType.CONTRACT)).thenReturn(contractRequestHandler);
		when(contractRequestHandler.readPermission()).thenReturn("contract.read");

		assertThatThrownBy(() -> requestService.getRequestDetail(7L))
			.isInstanceOf(AccessDeniedException.class);
	}

	@Test
	void listRequests_filtraPorLosEntityTypeQueElUsuarioPuedeLeer() {
		autenticarCon("termination.read");
		when(handlerRegistry.entityTypesReadableBy(any())).thenReturn(List.of(RequestEntityType.TERMINATION));
		when(requestRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));

		requestService.listRequests(new RequestFilterParams(), PageRequest.of(0, 20));

		verify(handlerRegistry).entityTypesReadableBy(any());
	}

	@Test
	void listRequesterOptions_withAllProjects_queriesWithoutProjectScopeAndSortsByName() {
		authenticateWithProjectScope(true, List.of());
		when(handlerRegistry.entityTypesReadableBy(any())).thenReturn(List.of(RequestEntityType.CONTRACT));
		List<RequesterOptionProjection> requesters = List.of(requester(2L, "Zoe Pérez"), requester(1L, "Ana Soto"));
		when(requestRepository.findRequesters(List.of(RequestEntityType.CONTRACT))).thenReturn(requesters);

		List<RequesterOptionDto> options = requestService.listRequesterOptions();

		assertThat(options).extracting(RequesterOptionDto::getName).containsExactly("Ana Soto", "Zoe Pérez");
		verify(requestRepository, never()).findRequestersInProjects(any(), any());
	}

	@Test
	void listRequesterOptions_withProjectScope_queriesOnlyAssignedProjects() {
		authenticateWithProjectScope(false, List.of(5L));
		when(handlerRegistry.entityTypesReadableBy(any())).thenReturn(List.of(RequestEntityType.CONTRACT));
		List<RequesterOptionProjection> requesters = List.of(requester(1L, "Ana Soto"));
		when(requestRepository.findRequestersInProjects(List.of(RequestEntityType.CONTRACT), List.of(5L))).thenReturn(requesters);

		assertThat(requestService.listRequesterOptions()).extracting(RequesterOptionDto::getId).containsExactly(1L);
		verify(requestRepository, never()).findRequesters(any());
	}

	@Test
	void listRequesterOptions_withoutAssignedProjects_returnsEmptyWithoutQuerying() {
		authenticateWithProjectScope(false, List.of());
		when(handlerRegistry.entityTypesReadableBy(any())).thenReturn(List.of(RequestEntityType.CONTRACT));

		assertThat(requestService.listRequesterOptions()).isEmpty();
		verify(requestRepository, never()).findRequestersInProjects(any(), any());
	}

	@Test
	void listRequesterOptions_withoutReadableTypes_returnsEmptyWithoutQuerying() {
		authenticateWithProjectScope(true, List.of());
		when(handlerRegistry.entityTypesReadableBy(any())).thenReturn(List.of());

		assertThat(requestService.listRequesterOptions()).isEmpty();
		verify(requestRepository, never()).findRequesters(any());
	}

	@Test
	void listRequesterOptions_sameUserWithTwoNames_returnsOneOption() {
		authenticateWithProjectScope(true, List.of());
		when(handlerRegistry.entityTypesReadableBy(any())).thenReturn(List.of(RequestEntityType.CONTRACT));
		List<RequesterOptionProjection> requesters = List.of(requester(1L, "Ana Soto"), requester(1L, "Ana Soto Rojas"));
		when(requestRepository.findRequesters(any())).thenReturn(requesters);

		assertThat(requestService.listRequesterOptions()).hasSize(1);
	}

	private void authenticateWithProjectScope(boolean allowedAllProjects, List<Long> projectIds) {
		JwtPrincipal principal = new JwtPrincipal(
			"9", "Rol", "Usuario", List.of("contract.read"), allowedAllProjects, projectIds, false, 1L);
		SecurityContextHolder.getContext().setAuthentication(
			new UsernamePasswordAuthenticationToken(principal, null, List.of(new SimpleGrantedAuthority("contract.read"))));
	}

	private RequesterOptionProjection requester(Long id, String name) {
		RequesterOptionProjection projection = mock(RequesterOptionProjection.class);
		when(projection.getId()).thenReturn(id);
		when(projection.getName()).thenReturn(name);
		return projection;
	}

	private void autenticarCon(String autoridad) {
		SecurityContextHolder.getContext().setAuthentication(
			new UsernamePasswordAuthenticationToken("usuario", null, List.of(new SimpleGrantedAuthority(autoridad))));
	}

	private Project proyectoConNombre(String name) {
		Project project = new Project();
		project.setName(name);
		return project;
	}

	private Request requestConId(Long id, RequestEntityType entityType) {
		Request request = new Request();
		request.setId(id);
		request.setEntityType(entityType);
		request.setAction(RequestAction.CREATE);
		return request;
	}

	private PlatformStatus statusConCodigo(String code) {
		PlatformStatus status = new PlatformStatus();
		status.setCode(code);
		return status;
	}

	private RequestStaffDataProjection staffDataProjection(
		Long entityId, String firstName, String paternalLastName, String maternalLastName,
		String identificationNumber, String jobTitleName
	) {
		return new RequestStaffDataProjection() {
			@Override
			public Long getEntityId() {
				return entityId;
			}

			@Override
			public IdentificationType getStaffIdentificationType() {
				return IdentificationType.RUT;
			}

			@Override
			public String getStaffIdentificationNumber() {
				return identificationNumber;
			}

			@Override
			public String getStaffFirstName() {
				return firstName;
			}

			@Override
			public String getStaffPaternalLastName() {
				return paternalLastName;
			}

			@Override
			public String getStaffMaternalLastName() {
				return maternalLastName;
			}

			@Override
			public String getJobTitleName() {
				return jobTitleName;
			}
		};
	}

	private DecideRequestDto decisionAprobada() {
		DecideRequestDto dto = new DecideRequestDto();
		dto.setDecision(ApprovalDecision.APPROVED);
		return dto;
	}
}
