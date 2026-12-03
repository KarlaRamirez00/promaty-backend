package com.promaty.rrhh.dto.file;

import org.springframework.core.io.Resource;

public record FileDownload(Resource resource, String fileName, String contentType) {
}
