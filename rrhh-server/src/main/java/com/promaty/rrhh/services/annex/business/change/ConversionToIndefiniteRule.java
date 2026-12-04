package com.promaty.rrhh.services.annex.business.change;

import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.promaty.rrhh.entity.Annex;
import com.promaty.rrhh.entity.AnnexChangeValues;
import com.promaty.rrhh.entity.AnnexTypeCode;
import com.promaty.rrhh.entity.Contract;
import com.promaty.rrhh.exception.ResourceNotFoundException;
import com.promaty.rrhh.repository.ContractTypeRepository;
import com.promaty.rrhh.services.contract.business.StaffContractPeriodPolicy;

@Component
public class ConversionToIndefiniteRule implements AnnexChangeRule {

	private static final String FIELD_ANNEX_TYPE = "annexTypeId";
	private static final String CODE_INDEFINITE = "I";

	private final ContractTypeRepository contractTypeRepository;
	private final StaffContractPeriodPolicy contractPeriodPolicy;

	public ConversionToIndefiniteRule(ContractTypeRepository contractTypeRepository, StaffContractPeriodPolicy contractPeriodPolicy) {
		this.contractTypeRepository = contractTypeRepository;
		this.contractPeriodPolicy = contractPeriodPolicy;
	}

	@Override
	public AnnexTypeCode supports() {
		return AnnexTypeCode.CONVERSION_TO_INDEFINITE;
	}

	@Override
	public Set<AnnexChangeField> fields() {
		return Set.of();
	}

	@Override
	public void validate(AnnexChangeValues values, Contract contract, Map<String, String> errors) {
		if (CODE_INDEFINITE.equals(contract.getContractType().getCode())) {
			errors.put(FIELD_ANNEX_TYPE, "El contrato ya es indefinido.");
			return;
		}
		contractPeriodPolicy.findConflict(contract.getStaff().getId(), contract.getStartDate(), null, contract.getId())
			.ifPresent(message -> errors.put(FIELD_ANNEX_TYPE, message));
	}

	@Override
	public void apply(Annex annex, Contract contract) {
		annex.setPreviousContractType(contract.getContractType());
		annex.setPreviousEndDate(contract.getEndDate());
		contract.setContractType(contractTypeRepository.findByCode(CODE_INDEFINITE)
			.orElseThrow(() -> new ResourceNotFoundException("El tipo de contrato indefinido no está sembrado.")));
		contract.setEndDate(null);
	}
}
