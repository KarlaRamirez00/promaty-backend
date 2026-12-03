package com.promaty.rrhh.services.staff.business;

import java.util.function.Function;

import org.springframework.data.jpa.domain.Specification;

import com.promaty.rrhh.entity.Contract;
import com.promaty.rrhh.entity.Staff;
import com.promaty.rrhh.services.shared.CurrentUserProjectAccess;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;

public final class StaffAccessSpecification {

	private StaffAccessSpecification() {
	}

	public static Specification<Staff> visibleToUser() {
		return (root, query, cb) -> {
			if (CurrentUserProjectAccess.allowedAllProjects()) {
				return cb.conjunction();
			}
			return cb.or(hasNoContract(root, query, cb), hasContractInUserProjects(root, query, cb));
		};
	}

	public static Specification<Staff> visibleToUserWithId(Long staffId) {
		return visibleToUser().and((root, query, cb) -> cb.equal(root.get("id"), staffId));
	}

	private static Predicate hasNoContract(Root<Staff> staff, CriteriaQuery<?> query, CriteriaBuilder cb) {
		return cb.not(cb.exists(contractsOf(staff, query, cb, contract -> cb.conjunction())));
	}

	private static Predicate hasContractInUserProjects(Root<Staff> staff, CriteriaQuery<?> query, CriteriaBuilder cb) {
		return cb.exists(contractsOf(
			staff,
			query,
			cb,
			contract -> contract.get("project").get("id").in(CurrentUserProjectAccess.projectIds())
		));
	}

	private static Subquery<Long> contractsOf(
		Root<Staff> staff,
		CriteriaQuery<?> query,
		CriteriaBuilder cb,
		Function<Root<Contract>, Predicate> restriction
	) {
		Subquery<Long> subquery = query.subquery(Long.class);
		Root<Contract> contract = subquery.from(Contract.class);
		subquery.select(contract.get("id")).where(cb.equal(contract.get("staff"), staff), restriction.apply(contract));
		return subquery;
	}
}
