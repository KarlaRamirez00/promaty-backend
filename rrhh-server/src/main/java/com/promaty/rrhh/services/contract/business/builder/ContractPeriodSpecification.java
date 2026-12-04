package com.promaty.rrhh.services.contract.business.builder;

import java.time.LocalDate;
import java.util.Collection;

import org.springframework.data.jpa.domain.Specification;

import com.promaty.rrhh.entity.Contract;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.From;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;

public final class ContractPeriodSpecification {

	private static final String START_DATE = "startDate";
	private static final String END_DATE = "endDate";

	private ContractPeriodSpecification() {
	}

	public static Specification<Contract> currentOn(LocalDate date) {
		return (root, query, cb) -> currentPredicate(root, cb, date);
	}

	public static Specification<Contract> ofStaff(Long staffId) {
		return (root, query, cb) -> cb.equal(root.get("staff").get("id"), staffId);
	}

	public static Specification<Contract> ofStaffIn(Collection<Long> staffIds) {
		return (root, query, cb) -> root.get("staff").get("id").in(staffIds);
	}

	public static Predicate currentPredicate(From<?, Contract> contract, CriteriaBuilder cb, LocalDate date) {
		Path<LocalDate> endDate = contract.get(END_DATE);
		return cb.and(
			cb.equal(contract.get("status").get("code"), Contract.STATUS_CODE_ACTIVE),
			cb.lessThanOrEqualTo(contract.<LocalDate>get(START_DATE), date),
			cb.or(cb.isNull(endDate), cb.greaterThanOrEqualTo(endDate, date))
		);
	}
}
