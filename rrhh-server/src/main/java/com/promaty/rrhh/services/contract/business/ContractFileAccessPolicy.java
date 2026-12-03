package com.promaty.rrhh.services.contract.business;

import org.springframework.stereotype.Component;

import com.promaty.rrhh.entity.AttachmentEntityType;
import com.promaty.rrhh.entity.Contract;
import com.promaty.rrhh.repository.ContractRepository;
import com.promaty.rrhh.services.shared.attachment.ProjectScopedFileAccessPolicy;

@Component
public class ContractFileAccessPolicy extends ProjectScopedFileAccessPolicy<Contract> {

	private static final String READ_AUTHORITY = "contract.read";

	public ContractFileAccessPolicy(ContractRepository contractRepository) {
		super(AttachmentEntityType.CONTRACT, READ_AUTHORITY, contractRepository);
	}
}
