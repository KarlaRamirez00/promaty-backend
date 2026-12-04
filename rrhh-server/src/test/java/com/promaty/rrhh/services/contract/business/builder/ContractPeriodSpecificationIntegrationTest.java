package com.promaty.rrhh.services.contract.business.builder;

import static com.promaty.rrhh.services.contract.business.builder.ContractPeriodSpecification.currentOn;
import static com.promaty.rrhh.services.contract.business.builder.ContractPeriodSpecification.ofStaff;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;

import com.promaty.rrhh.entity.Contract;
import com.promaty.rrhh.repository.ContractRepository;

@SpringBootTest
@Transactional(readOnly = true)
class ContractPeriodSpecificationIntegrationTest {

	@Autowired
	private ContractRepository contractRepository;

	@Test
	void currentOn_includesActiveContractOnlyWithinItsPeriod() {
		Optional<Contract> active = contractRepository.findAll().stream()
			.filter(contract -> Contract.STATUS_CODE_ACTIVE.equals(contract.getStatus().getCode()))
			.findFirst();
		assumeTrue(active.isPresent(), "la base no tiene contratos activos");
		Contract contract = active.get();

		assertThat(isCurrentOn(contract, contract.getStartDate())).isTrue();
		assertThat(isCurrentOn(contract, contract.getStartDate().minusDays(1))).isFalse();
		if (contract.getEndDate() == null) {
			assertThat(isCurrentOn(contract, contract.getStartDate().plusYears(50))).isTrue();
		} else {
			assertThat(isCurrentOn(contract, contract.getEndDate())).isTrue();
			assertThat(isCurrentOn(contract, contract.getEndDate().plusDays(1))).isFalse();
		}
	}

	@Test
	void currentOn_excludesContractsThatAreNotActive() {
		Optional<Contract> notActive = contractRepository.findAll().stream()
			.filter(contract -> !Contract.STATUS_CODE_ACTIVE.equals(contract.getStatus().getCode()))
			.findFirst();
		assumeTrue(notActive.isPresent(), "la base no tiene contratos en otro estado");

		assertThat(isCurrentOn(notActive.get(), notActive.get().getStartDate())).isFalse();
	}

	private boolean isCurrentOn(Contract contract, LocalDate date) {
		Specification<Contract> sameContract = (root, query, cb) -> cb.equal(root.get("id"), contract.getId());
		return contractRepository.exists(currentOn(date).and(ofStaff(contract.getStaff().getId())).and(sameContract));
	}
}
