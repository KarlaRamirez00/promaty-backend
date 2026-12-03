package com.promaty.rrhh.services.staff.business;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.promaty.rrhh.repository.StaffRepository;
import com.promaty.security.JwtPrincipal;

@SpringBootTest
class StaffAccessSpecificationIntegrationTest {

	private static final long UNASSIGNED_PROJECT_ID = -1L;

	@Autowired
	private StaffRepository staffRepository;

	@AfterEach
	void clearContext() {
		SecurityContextHolder.clearContext();
	}

	private static void authenticateWithProjects(boolean allowedAllProjects, List<Long> projectIds) {
		JwtPrincipal principal = new JwtPrincipal("1", "Editor", "Test", List.of(), allowedAllProjects, projectIds, false, 1L);
		SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(principal, null, List.of()));
	}

	@Test
	void visibleToUser_conAccesoATodosLosProyectos_veTodosLosColaboradores() {
		authenticateWithProjects(true, List.of());

		long visibles = staffRepository.count(StaffAccessSpecification.visibleToUser());

		assertThat(visibles).isEqualTo(staffRepository.count());
	}

	@Test
	void visibleToUser_conProyectosAsignados_laConsultaSeEjecutaContraLaBaseReal() {
		authenticateWithProjects(false, List.of(UNASSIGNED_PROJECT_ID));

		assertThatNoException().isThrownBy(() -> {
			long visibles = staffRepository.count(StaffAccessSpecification.visibleToUser());
			assertThat(visibles).isLessThanOrEqualTo(staffRepository.count());
		});
	}

	@Test
	void visibleToUserWithId_colaboradorInexistente_noEsVisible() {
		authenticateWithProjects(true, List.of());

		assertThat(staffRepository.exists(StaffAccessSpecification.visibleToUserWithId(Long.MAX_VALUE))).isFalse();
	}
}
