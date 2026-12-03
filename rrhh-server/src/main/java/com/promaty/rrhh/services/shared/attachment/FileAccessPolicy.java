package com.promaty.rrhh.services.shared.attachment;

import com.promaty.rrhh.entity.AttachmentEntityType;

public interface FileAccessPolicy {

	AttachmentEntityType entityType();

	boolean canDownload(Long entityId);
}
