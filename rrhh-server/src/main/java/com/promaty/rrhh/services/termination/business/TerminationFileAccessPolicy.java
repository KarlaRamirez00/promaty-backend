package com.promaty.rrhh.services.termination.business;

import org.springframework.stereotype.Component;

import com.promaty.rrhh.entity.AttachmentEntityType;
import com.promaty.rrhh.entity.Termination;
import com.promaty.rrhh.repository.TerminationRepository;
import com.promaty.rrhh.services.shared.attachment.ProjectScopedFileAccessPolicy;

@Component
public class TerminationFileAccessPolicy extends ProjectScopedFileAccessPolicy<Termination> {

	private static final String READ_AUTHORITY = "termination.read";

	public TerminationFileAccessPolicy(TerminationRepository terminationRepository) {
		super(AttachmentEntityType.TERMINATION, READ_AUTHORITY, terminationRepository);
	}
}
