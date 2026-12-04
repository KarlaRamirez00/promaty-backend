package com.promaty.rrhh.services.contract.business;

import static com.promaty.rrhh.services.contract.business.builder.ContractPeriodSpecification.currentOn;
import static com.promaty.rrhh.services.contract.business.builder.ContractPeriodSpecification.ofStaff;
import static com.promaty.rrhh.services.contract.business.builder.ContractPeriodSpecification.ofStaffIn;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.promaty.rrhh.entity.Contract;
import com.promaty.rrhh.repository.ContractRepository;

@Component
public class StaffContractPeriodPolicy {

	public static final String OVERLAP_MESSAGE = "Las fechas se cruzan con otro contrato del colaborador.";
	public static final String CONTINUATION_MESSAGE = "Las fechas continúan el contrato vigente; corresponde un anexo de prórroga.";
	public static final String OPEN_INDEFINITE_MESSAGE =
		"El colaborador tiene un contrato indefinido vigente; primero debe tramitarse su finiquito.";

	private static final String CODE_TERMINATED = "TERMINATED";
	private static final List<String> COMPARED_STATUS_CODES = List.of(
		Contract.STATUS_CODE_ACTIVE, "PENDING_APPROVAL", "PENDING_VALIDATION", "SYNC_ERROR", CODE_TERMINATED
	);

	private final ContractRepository contractRepository;

	public StaffContractPeriodPolicy(ContractRepository contractRepository) {
		this.contractRepository = contractRepository;
	}

	public Optional<String> findConflict(Long staffId, LocalDate startDate, LocalDate endDate, Long excludingContractId) {
		List<Contract> others = contractRepository.findByStaffIdAndStatus_CodeIn(staffId, COMPARED_STATUS_CODES).stream()
			.filter(contract -> !contract.getId().equals(excludingContractId))
			.toList();

		Optional<String> overlap = others.stream()
			.filter(contract -> overlaps(contract, startDate, endDate))
			.findFirst()
			.map(StaffContractPeriodPolicy::overlapMessage);
		if (overlap.isPresent()) {
			return overlap;
		}
		return others.stream()
			.filter(contract -> isContiguous(contract, startDate, endDate))
			.findFirst()
			.map(contract -> CONTINUATION_MESSAGE);
	}

	public Optional<Contract> findCurrent(Long staffId) {
		return contractRepository.findOne(currentOn(LocalDate.now()).and(ofStaff(staffId)));
	}

	public Map<Long, Contract> findCurrentByStaffIds(Collection<Long> staffIds) {
		if (staffIds.isEmpty()) {
			return Map.of();
		}
		return contractRepository.findAll(currentOn(LocalDate.now()).and(ofStaffIn(staffIds))).stream()
			.collect(Collectors.toMap(contract -> contract.getStaff().getId(), Function.identity()));
	}

	private static boolean overlaps(Contract contract, LocalDate startDate, LocalDate endDate) {
		return !contract.getStartDate().isAfter(orMax(endDate)) && !startDate.isAfter(orMax(contract.getEndDate()));
	}

	private static boolean isContiguous(Contract contract, LocalDate startDate, LocalDate endDate) {
		if (CODE_TERMINATED.equals(contract.getStatus().getCode())) {
			return false;
		}
		boolean startsRightAfter = contract.getEndDate() != null && startDate.equals(contract.getEndDate().plusDays(1));
		boolean endsRightBefore = endDate != null && endDate.plusDays(1).equals(contract.getStartDate());
		return startsRightAfter || endsRightBefore;
	}

	private static String overlapMessage(Contract contract) {
		boolean openIndefinite = contract.getEndDate() == null
			&& Contract.STATUS_CODE_ACTIVE.equals(contract.getStatus().getCode());
		return openIndefinite ? OPEN_INDEFINITE_MESSAGE : OVERLAP_MESSAGE;
	}

	private static LocalDate orMax(LocalDate date) {
		return date != null ? date : LocalDate.MAX;
	}
}
