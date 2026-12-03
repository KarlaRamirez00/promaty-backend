package com.promaty.rrhh.services.shared.attachment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import com.promaty.rrhh.entity.Annex;
import com.promaty.rrhh.entity.AttachmentEntityType;
import com.promaty.rrhh.entity.Contract;
import com.promaty.rrhh.entity.Termination;
import com.promaty.rrhh.repository.AnnexRepository;
import com.promaty.rrhh.repository.ContractRepository;
import com.promaty.rrhh.repository.TerminationRepository;
import com.promaty.rrhh.services.annex.business.AnnexFileAccessPolicy;
import com.promaty.rrhh.services.contract.business.ContractFileAccessPolicy;
import com.promaty.rrhh.services.termination.business.TerminationFileAccessPolicy;

@ExtendWith(MockitoExtension.class)
class ProjectScopedFileAccessPolicyTest {

	private static final Long ENTITY_ID = 7L;

	@Mock
	private ContractRepository contractRepository;

	@Mock
	private TerminationRepository terminationRepository;

	@Mock
	private AnnexRepository annexRepository;

	@InjectMocks
	private ContractFileAccessPolicy contractPolicy;

	@InjectMocks
	private TerminationFileAccessPolicy terminationPolicy;

	@InjectMocks
	private AnnexFileAccessPolicy annexPolicy;

	@AfterEach
	void clearContext() {
		SecurityContextHolder.clearContext();
	}

	private static void authenticateWith(String... authorities) {
		List<SimpleGrantedAuthority> granted = List.of(authorities).stream().map(SimpleGrantedAuthority::new).toList();
		SecurityContextHolder.getContext()
			.setAuthentication(new UsernamePasswordAuthenticationToken("user", null, granted));
	}

	@Test
	void entityType_cadaPoliticaDeclaraSuDominio() {
		assertThat(contractPolicy.entityType()).isEqualTo(AttachmentEntityType.CONTRACT);
		assertThat(terminationPolicy.entityType()).isEqualTo(AttachmentEntityType.TERMINATION);
		assertThat(annexPolicy.entityType()).isEqualTo(AttachmentEntityType.ANNEX);
	}

	@Test
	void canDownload_contratoConPermisoYRegistroVisible_permite() {
		authenticateWith("contract.read");
		when(contractRepository.exists(org.mockito.ArgumentMatchers.<Specification<Contract>>any())).thenReturn(true);

		assertThat(contractPolicy.canDownload(ENTITY_ID)).isTrue();
	}

	@Test
	void canDownload_contratoConPermisoPeroFueraDeSusProyectos_deniega() {
		authenticateWith("contract.read");
		when(contractRepository.exists(org.mockito.ArgumentMatchers.<Specification<Contract>>any())).thenReturn(false);

		assertThat(contractPolicy.canDownload(ENTITY_ID)).isFalse();
	}

	@Test
	void canDownload_contratoSinPermisoDeLectura_denegaSinConsultarLaBase() {
		authenticateWith("annex.read");

		assertThat(contractPolicy.canDownload(ENTITY_ID)).isFalse();
		verify(contractRepository, never()).exists(any(Specification.class));
	}

	@Test
	void canDownload_sinAutenticacion_deniega() {
		assertThat(contractPolicy.canDownload(ENTITY_ID)).isFalse();
		assertThat(terminationPolicy.canDownload(ENTITY_ID)).isFalse();
		assertThat(annexPolicy.canDownload(ENTITY_ID)).isFalse();
	}

	@Test
	void canDownload_finiquitoRequierePermisoTerminationRead() {
		authenticateWith("contract.read");
		assertThat(terminationPolicy.canDownload(ENTITY_ID)).isFalse();

		authenticateWith("termination.read");
		when(terminationRepository.exists(org.mockito.ArgumentMatchers.<Specification<Termination>>any())).thenReturn(true);
		assertThat(terminationPolicy.canDownload(ENTITY_ID)).isTrue();
	}

	@Test
	void canDownload_anexoRequierePermisoAnnexRead() {
		authenticateWith("contract.read");
		assertThat(annexPolicy.canDownload(ENTITY_ID)).isFalse();

		authenticateWith("annex.read");
		when(annexRepository.exists(org.mockito.ArgumentMatchers.<Specification<Annex>>any())).thenReturn(true);
		assertThat(annexPolicy.canDownload(ENTITY_ID)).isTrue();
	}
}
