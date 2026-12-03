package com.promaty.rrhh.services.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.promaty.rrhh.entity.Annex;
import com.promaty.rrhh.entity.Contract;
import com.promaty.rrhh.entity.Project;
import com.promaty.rrhh.entity.Request;
import com.promaty.rrhh.entity.Termination;
import com.promaty.rrhh.repository.AnnexRepository;
import com.promaty.rrhh.repository.ContractRepository;
import com.promaty.rrhh.repository.ProjectRepository;
import com.promaty.rrhh.repository.RequestRepository;
import com.promaty.rrhh.repository.TerminationRepository;
import com.promaty.security.JwtPrincipal;

@SpringBootTest
class ProjectAccessSpecificationIntegrationTest {

	private static final long PROJECT_WITHOUT_ACCESS = -1L;

	@Autowired
	private ContractRepository contractRepository;
	@Autowired
	private AnnexRepository annexRepository;
	@Autowired
	private TerminationRepository terminationRepository;
	@Autowired
	private RequestRepository requestRepository;
	@Autowired
	private ProjectRepository projectRepository;

	@AfterEach
	void clearContext() {
		SecurityContextHolder.clearContext();
	}

	private static void authenticate(boolean allowedAllProjects, List<Long> projectIds) {
		JwtPrincipal principal = new JwtPrincipal("1", "Test", "Test", List.of(), allowedAllProjects, projectIds, false, 1L);
		SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(principal, null, List.of()));
	}

	@Test
	void onProjectWithId_contract_hidesRecordsOutsideTheUsersProjects() {
		Optional<Contract> any = contractRepository.findAll().stream().findFirst();
		assumeTrue(any.isPresent(), "la base no tiene contratos");
		Long id = any.get().getId();
		Long projectId = any.get().getProject().getId();

		authenticate(false, List.of(PROJECT_WITHOUT_ACCESS));
		assertThat(contractRepository.findOne(ProjectAccessSpecification.<Contract>onProjectWithId(id))).isEmpty();

		authenticate(false, List.of(projectId));
		assertThat(contractRepository.findOne(ProjectAccessSpecification.<Contract>onProjectWithId(id))).isPresent();

		authenticate(true, List.of());
		assertThat(contractRepository.findOne(ProjectAccessSpecification.<Contract>onProjectWithId(id))).isPresent();
	}

	@Test
	void onProjectWithId_annex_hidesRecordsOutsideTheUsersProjects() {
		Optional<Annex> any = annexRepository.findAll().stream().findFirst();
		assumeTrue(any.isPresent(), "la base no tiene anexos");

		authenticate(false, List.of(PROJECT_WITHOUT_ACCESS));

		assertThat(annexRepository.findOne(ProjectAccessSpecification.<Annex>onProjectWithId(any.get().getId()))).isEmpty();
	}

	@Test
	void onProjectWithId_termination_hidesRecordsOutsideTheUsersProjects() {
		Optional<Termination> any = terminationRepository.findAll().stream().findFirst();
		assumeTrue(any.isPresent(), "la base no tiene finiquitos");

		authenticate(false, List.of(PROJECT_WITHOUT_ACCESS));

		assertThat(terminationRepository.findOne(ProjectAccessSpecification.<Termination>onProjectWithId(any.get().getId()))).isEmpty();
	}

	@Test
	void onProjectWithId_request_hidesRecordsOutsideTheUsersProjects() {
		Optional<Request> any = requestRepository.findAll().stream().findFirst();
		assumeTrue(any.isPresent(), "la base no tiene solicitudes");

		authenticate(false, List.of(PROJECT_WITHOUT_ACCESS));

		assertThat(requestRepository.findOne(ProjectAccessSpecification.<Request>onProjectWithId(any.get().getId()))).isEmpty();
	}

	@Test
	void onProjectIdWithId_project_hidesProjectsNotAssignedToTheUser() {
		Optional<Project> any = projectRepository.findAll().stream().findFirst();
		assumeTrue(any.isPresent(), "la base no tiene proyectos");
		Long id = any.get().getId();

		authenticate(false, List.of(PROJECT_WITHOUT_ACCESS));
		assertThat(projectRepository.findOne(ProjectAccessSpecification.<Project>onProjectIdWithId(id))).isEmpty();

		authenticate(false, List.of(id));
		assertThat(projectRepository.findOne(ProjectAccessSpecification.<Project>onProjectIdWithId(id))).isPresent();
	}
}
