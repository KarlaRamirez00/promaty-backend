package com.promaty.rrhh.services.staff.business;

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

import com.promaty.rrhh.entity.AttachmentEntityType;
import com.promaty.rrhh.entity.Staff;
import com.promaty.rrhh.repository.StaffRepository;

@ExtendWith(MockitoExtension.class)
class StaffFileAccessPolicyTest {

	@Mock
	private StaffRepository staffRepository;

	@InjectMocks
	private StaffFileAccessPolicy policy;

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
	void entityType_esStaff() {
		assertThat(policy.entityType()).isEqualTo(AttachmentEntityType.STAFF);
	}

	@Test
	void canDownload_conStaffReadYFichaVisible_permite() {
		authenticateWith("staff.read");
		when(staffRepository.exists(org.mockito.ArgumentMatchers.<Specification<Staff>>any())).thenReturn(true);

		assertThat(policy.canDownload(1L)).isTrue();
	}

	@Test
	void canDownload_conStaffReadPeroFichaFueraDeSusProyectos_deniega() {
		authenticateWith("staff.read");
		when(staffRepository.exists(org.mockito.ArgumentMatchers.<Specification<Staff>>any())).thenReturn(false);

		assertThat(policy.canDownload(1L)).isFalse();
	}

	@Test
	void canDownload_sinStaffRead_denegaSinConsultarLaBase() {
		authenticateWith("contract.read");

		assertThat(policy.canDownload(1L)).isFalse();
		verify(staffRepository, never()).exists(any(Specification.class));
	}

	@Test
	void canDownload_sinAutenticacion_deniega() {
		assertThat(policy.canDownload(1L)).isFalse();
	}
}
