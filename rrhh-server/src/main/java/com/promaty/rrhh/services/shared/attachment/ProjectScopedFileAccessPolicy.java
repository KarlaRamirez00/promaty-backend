package com.promaty.rrhh.services.shared.attachment;

import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.promaty.rrhh.entity.AttachmentEntityType;
import com.promaty.rrhh.services.shared.CurrentUserAuthorities;
import com.promaty.rrhh.services.shared.ProjectAccessSpecification;

public abstract class ProjectScopedFileAccessPolicy<T> implements FileAccessPolicy {

	private final AttachmentEntityType entityType;
	private final String readAuthority;
	private final JpaSpecificationExecutor<T> repository;

	protected ProjectScopedFileAccessPolicy(
		AttachmentEntityType entityType,
		String readAuthority,
		JpaSpecificationExecutor<T> repository
	) {
		this.entityType = entityType;
		this.readAuthority = readAuthority;
		this.repository = repository;
	}

	@Override
	public AttachmentEntityType entityType() {
		return entityType;
	}

	@Override
	public boolean canDownload(Long entityId) {
		if (!CurrentUserAuthorities.get().contains(readAuthority)) {
			return false;
		}
		return repository.exists(ProjectAccessSpecification.<T>onProjectWithId(entityId));
	}
}
