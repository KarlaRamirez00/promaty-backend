package com.promaty.rrhh.services.termination.business.validation;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.promaty.rrhh.entity.Contract;
import com.promaty.rrhh.entity.PlatformStatus;
import com.promaty.rrhh.entity.Staff;
import com.promaty.rrhh.entity.Termination;
import com.promaty.rrhh.exception.BusinessValidationException;
import com.promaty.rrhh.services.contract.business.StaffContractPeriodPolicy;
import com.promaty.rrhh.services.holidayprovider.BusinessDayCalculator;

@ExtendWith(MockitoExtension.class)
class TerminationAnnulmentValidationTest {

	private static final Long STAFF_ID = 4L;
	private static final Long CONTRACT_ID = 12L;
	private static final LocalDate INICIO_CONTRATO = LocalDate.of(2026, 6, 1);
	private static final LocalDate TERMINO_ORIGINAL = LocalDate.of(2027, 5, 31);

	@Mock
	private BusinessDayCalculator businessDayCalculator;
	@Mock
	private StaffContractPeriodPolicy contractPeriodPolicy;

	@InjectMocks
	private TerminationAnnulmentValidation validation;

	@Test
	void validateAnnul_conStatusNoAprobado_lanzaErrorEnStatus() {
		Termination termination = terminacionConStatus("PENDING_VALIDATION");

		assertThatThrownBy(() -> validation.validateAnnul(termination))
			.isInstanceOf(BusinessValidationException.class)
			.satisfies(ex -> org.assertj.core.api.Assertions.assertThat(((BusinessValidationException) ex).getErrorFields())
				.containsKey("status"));
	}

	@Test
	void validateAnnul_dentroDelPlazo_noLanzaExcepcion() {
		Termination termination = terminacionConStatus("APPROVED");
		when(businessDayCalculator.countBusinessDaysBetween(termination.getUpdatedAt().toLocalDate(), LocalDate.now()))
			.thenReturn(3L);

		assertThatCode(() -> validation.validateAnnul(termination)).doesNotThrowAnyException();
	}

	@Test
	void validateAnnul_fueraDelPlazo_lanzaErrorEnStatus() {
		Termination termination = terminacionConStatus("APPROVED");
		when(businessDayCalculator.countBusinessDaysBetween(termination.getUpdatedAt().toLocalDate(), LocalDate.now()))
			.thenReturn(6L);

		assertThatThrownBy(() -> validation.validateAnnul(termination))
			.isInstanceOf(BusinessValidationException.class)
			.satisfies(ex -> org.assertj.core.api.Assertions.assertThat(((BusinessValidationException) ex).getErrorFields())
				.containsKey("status"));
	}

	@Test
	void validateAnnul_restoredPeriodCollidesWithAnotherContract_rejectsInStatus() {
		Termination termination = terminacionConStatus("APPROVED");
		when(businessDayCalculator.countBusinessDaysBetween(termination.getUpdatedAt().toLocalDate(), LocalDate.now()))
			.thenReturn(1L);
		when(contractPeriodPolicy.findConflict(STAFF_ID, INICIO_CONTRATO, TERMINO_ORIGINAL, CONTRACT_ID))
			.thenReturn(Optional.of(StaffContractPeriodPolicy.OVERLAP_MESSAGE));

		assertThatThrownBy(() -> validation.validateAnnul(termination))
			.isInstanceOf(BusinessValidationException.class)
			.satisfies(ex -> org.assertj.core.api.Assertions.assertThat(((BusinessValidationException) ex).getErrorFields())
				.containsKey("status"));
	}

	private Termination terminacionConStatus(String code) {
		PlatformStatus status = new PlatformStatus();
		status.setCode(code);
		Staff staff = new Staff();
		staff.setId(STAFF_ID);
		Contract contract = new Contract();
		contract.setId(CONTRACT_ID);
		contract.setStaff(staff);
		contract.setStartDate(INICIO_CONTRATO);

		Termination termination = new Termination();
		termination.setStatus(status);
		termination.setContract(contract);
		termination.setContractEndDateBeforeTermination(TERMINO_ORIGINAL);
		termination.setUpdatedAt(LocalDateTime.now());
		return termination;
	}
}
