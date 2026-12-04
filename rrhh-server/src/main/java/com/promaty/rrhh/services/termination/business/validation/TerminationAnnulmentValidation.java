package com.promaty.rrhh.services.termination.business.validation;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.promaty.rrhh.entity.Contract;
import com.promaty.rrhh.entity.Termination;
import com.promaty.rrhh.exception.BusinessValidationException;
import com.promaty.rrhh.services.contract.business.StaffContractPeriodPolicy;
import com.promaty.rrhh.services.holidayprovider.BusinessDayCalculator;

@Component
public class TerminationAnnulmentValidation {

	private static final String VALIDATION_MESSAGE = "La validacion fallo para uno o mas campos.";
	private static final String CODE_APPROVED = "APPROVED";
	private static final long MAX_BUSINESS_DAYS = 5;
	private static final String FIELD_STATUS = "status";
	private static final String RESTORED_PERIOD_CONFLICT_MESSAGE =
		"No se puede anular: el contrato volvería a vigencia con fechas que chocan con otro contrato del colaborador.";

	private final BusinessDayCalculator businessDayCalculator;
	private final StaffContractPeriodPolicy contractPeriodPolicy;

	public TerminationAnnulmentValidation(
		BusinessDayCalculator businessDayCalculator,
		StaffContractPeriodPolicy contractPeriodPolicy
	) {
		this.businessDayCalculator = businessDayCalculator;
		this.contractPeriodPolicy = contractPeriodPolicy;
	}

	public void validateAnnul(Termination termination) {
		Map<String, String> errors = new LinkedHashMap<>();

		if (!CODE_APPROVED.equals(termination.getStatus().getCode())) {
			errors.put(FIELD_STATUS, "Solo un finiquito aprobado puede ser anulado.");
			throwIfErrors(errors);
			return;
		}

		LocalDate approvalDate = termination.getUpdatedAt().toLocalDate();
		long businessDaysElapsed = businessDayCalculator.countBusinessDaysBetween(approvalDate, LocalDate.now());
		if (businessDaysElapsed > MAX_BUSINESS_DAYS) {
			errors.put(FIELD_STATUS, "El plazo de " + MAX_BUSINESS_DAYS + " días hábiles para anular este finiquito ya venció.");
		}
		collectRestoredPeriodConflict(termination, errors);

		throwIfErrors(errors);
	}

	private void collectRestoredPeriodConflict(Termination termination, Map<String, String> errors) {
		Contract contract = termination.getContract();
		boolean conflict = contractPeriodPolicy.findConflict(
			contract.getStaff().getId(), contract.getStartDate(), termination.getContractEndDateBeforeTermination(), contract.getId()
		).isPresent();
		if (conflict) {
			errors.putIfAbsent(FIELD_STATUS, RESTORED_PERIOD_CONFLICT_MESSAGE);
		}
	}

	private void throwIfErrors(Map<String, String> errors) {
		if (!errors.isEmpty()) {
			throw new BusinessValidationException(VALIDATION_MESSAGE, errors);
		}
	}
}
