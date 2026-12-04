package com.promaty.rrhh.services.contract.business;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;

import com.promaty.rrhh.entity.Contract;
import com.promaty.rrhh.entity.PlatformStatus;
import com.promaty.rrhh.entity.Staff;
import com.promaty.rrhh.repository.ContractRepository;

@ExtendWith(MockitoExtension.class)
class StaffContractPeriodPolicyTest {

	private static final Long STAFF_ID = 7L;
	private static final LocalDate JAN_1 = LocalDate.of(2027, 1, 1);
	private static final LocalDate JAN_10 = LocalDate.of(2027, 1, 10);

	@Mock
	private ContractRepository contractRepository;

	@InjectMocks
	private StaffContractPeriodPolicy policy;

	@Test
	void findConflict_overlappingPeriods_returnsOverlapMessage() {
		givenExisting(contract(1L, "ACTIVE", JAN_1, JAN_10));

		assertThat(policy.findConflict(STAFF_ID, LocalDate.of(2027, 1, 8), LocalDate.of(2027, 1, 20), null))
			.contains(StaffContractPeriodPolicy.OVERLAP_MESSAGE);
	}

	@Test
	void findConflict_activeOpenIndefinite_returnsTerminationFirstMessage() {
		givenExisting(contract(1L, "ACTIVE", JAN_1, null));

		assertThat(policy.findConflict(STAFF_ID, LocalDate.of(2027, 6, 1), LocalDate.of(2027, 6, 30), null))
			.contains(StaffContractPeriodPolicy.OPEN_INDEFINITE_MESSAGE);
	}

	@Test
	void findConflict_pendingOpenIndefinite_returnsOverlapMessage() {
		givenExisting(contract(1L, "PENDING_VALIDATION", JAN_1, null));

		assertThat(policy.findConflict(STAFF_ID, LocalDate.of(2027, 6, 1), null, null))
			.contains(StaffContractPeriodPolicy.OVERLAP_MESSAGE);
	}

	@Test
	void findConflict_newStartsRightAfterExisting_returnsContinuationMessage() {
		givenExisting(contract(1L, "ACTIVE", JAN_1, JAN_10));

		assertThat(policy.findConflict(STAFF_ID, LocalDate.of(2027, 1, 11), LocalDate.of(2027, 1, 20), null))
			.contains(StaffContractPeriodPolicy.CONTINUATION_MESSAGE);
	}

	@Test
	void findConflict_newEndsRightBeforeExisting_returnsContinuationMessage() {
		givenExisting(contract(1L, "PENDING_APPROVAL", LocalDate.of(2027, 1, 11), LocalDate.of(2027, 1, 20)));

		assertThat(policy.findConflict(STAFF_ID, JAN_1, JAN_10, null))
			.contains(StaffContractPeriodPolicy.CONTINUATION_MESSAGE);
	}

	@Test
	void findConflict_freeDaysBetween_returnsEmpty() {
		givenExisting(contract(1L, "ACTIVE", JAN_1, JAN_10));

		assertThat(policy.findConflict(STAFF_ID, LocalDate.of(2027, 1, 15), LocalDate.of(2027, 1, 30), null)).isEmpty();
	}

	@Test
	void findConflict_terminatedContract_countsForOverlap() {
		givenExisting(contract(1L, "TERMINATED", JAN_1, JAN_10));

		assertThat(policy.findConflict(STAFF_ID, LocalDate.of(2027, 1, 5), LocalDate.of(2027, 1, 20), null))
			.contains(StaffContractPeriodPolicy.OVERLAP_MESSAGE);
	}

	@Test
	void findConflict_terminatedContract_doesNotCountAsContinuation() {
		givenExisting(contract(1L, "TERMINATED", JAN_1, JAN_10));

		assertThat(policy.findConflict(STAFF_ID, LocalDate.of(2027, 1, 11), LocalDate.of(2027, 1, 20), null)).isEmpty();
	}

	@Test
	void findConflict_excludedContract_isIgnored() {
		givenExisting(contract(1L, "PENDING_VALIDATION", JAN_1, JAN_10));

		assertThat(policy.findConflict(STAFF_ID, JAN_1, JAN_10, 1L)).isEmpty();
	}

	@Test
	void findConflict_overlapWinsOverContinuation() {
		givenExisting(
			contract(1L, "ACTIVE", JAN_1, JAN_10),
			contract(2L, "ACTIVE", LocalDate.of(2027, 1, 20), LocalDate.of(2027, 1, 31))
		);

		assertThat(policy.findConflict(STAFF_ID, LocalDate.of(2027, 1, 11), LocalDate.of(2027, 1, 25), null))
			.contains(StaffContractPeriodPolicy.OVERLAP_MESSAGE);
	}

	@Test
	void findConflict_comparesOnlyCountedStatuses() {
		when(contractRepository.findByStaffIdAndStatus_CodeIn(eq(STAFF_ID), anyList())).thenAnswer(invocation -> {
			List<String> codes = invocation.getArgument(1);
			assertThat(codes)
				.containsExactlyInAnyOrder("ACTIVE", "PENDING_APPROVAL", "PENDING_VALIDATION", "SYNC_ERROR", "TERMINATED");
			return List.of();
		});

		assertThat(policy.findConflict(STAFF_ID, JAN_1, JAN_10, null)).isEmpty();
	}

	@Test
	@SuppressWarnings("unchecked")
	void findCurrent_delegatesToCurrentSpecification() {
		Contract current = contract(1L, "ACTIVE", JAN_1, null);
		when(contractRepository.findOne(any(Specification.class))).thenReturn(Optional.of(current));

		assertThat(policy.findCurrent(STAFF_ID)).contains(current);
	}

	@Test
	@SuppressWarnings("unchecked")
	void findCurrentByStaffIds_mapsContractsByStaffId() {
		Contract current = contract(1L, "ACTIVE", JAN_1, null);
		when(contractRepository.findAll(any(Specification.class))).thenReturn(List.of(current));

		Map<Long, Contract> result = policy.findCurrentByStaffIds(List.of(STAFF_ID));

		assertThat(result).containsEntry(STAFF_ID, current);
	}

	@Test
	void findCurrentByStaffIds_emptyIds_skipsQuery() {
		assertThat(policy.findCurrentByStaffIds(List.of())).isEmpty();
		verifyNoInteractions(contractRepository);
	}

	private void givenExisting(Contract... contracts) {
		when(contractRepository.findByStaffIdAndStatus_CodeIn(eq(STAFF_ID), anyList())).thenReturn(List.of(contracts));
	}

	private static Contract contract(Long id, String statusCode, LocalDate startDate, LocalDate endDate) {
		PlatformStatus status = new PlatformStatus();
		status.setCode(statusCode);
		Staff staff = new Staff();
		staff.setId(STAFF_ID);
		Contract contract = new Contract();
		contract.setId(id);
		contract.setStaff(staff);
		contract.setStatus(status);
		contract.setStartDate(startDate);
		contract.setEndDate(endDate);
		return contract;
	}
}
