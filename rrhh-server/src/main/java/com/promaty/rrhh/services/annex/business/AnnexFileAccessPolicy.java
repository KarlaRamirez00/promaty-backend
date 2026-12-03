package com.promaty.rrhh.services.annex.business;

import org.springframework.stereotype.Component;

import com.promaty.rrhh.entity.Annex;
import com.promaty.rrhh.entity.AttachmentEntityType;
import com.promaty.rrhh.repository.AnnexRepository;
import com.promaty.rrhh.services.shared.attachment.ProjectScopedFileAccessPolicy;

@Component
public class AnnexFileAccessPolicy extends ProjectScopedFileAccessPolicy<Annex> {

	private static final String READ_AUTHORITY = "annex.read";

	public AnnexFileAccessPolicy(AnnexRepository annexRepository) {
		super(AttachmentEntityType.ANNEX, READ_AUTHORITY, annexRepository);
	}
}
