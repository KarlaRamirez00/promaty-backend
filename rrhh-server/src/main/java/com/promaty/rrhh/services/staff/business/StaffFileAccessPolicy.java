package com.promaty.rrhh.services.staff.business;

import org.springframework.stereotype.Component;

import com.promaty.rrhh.entity.AttachmentEntityType;
import com.promaty.rrhh.repository.StaffRepository;
import com.promaty.rrhh.services.shared.CurrentUserAuthorities;
import com.promaty.rrhh.services.shared.attachment.FileAccessPolicy;

@Component
public class StaffFileAccessPolicy implements FileAccessPolicy {

	private static final String READ_AUTHORITY = "staff.read";

	private final StaffRepository staffRepository;

	public StaffFileAccessPolicy(StaffRepository staffRepository) {
		this.staffRepository = staffRepository;
	}

	@Override
	public AttachmentEntityType entityType() {
		return AttachmentEntityType.STAFF;
	}

	@Override
	public boolean canDownload(Long entityId) {
		return CurrentUserAuthorities.get().contains(READ_AUTHORITY)
			&& staffRepository.exists(StaffAccessSpecification.visibleToUserWithId(entityId));
	}
}
