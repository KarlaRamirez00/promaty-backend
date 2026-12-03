package com.promaty.rrhh.services.file;

import com.promaty.rrhh.dto.file.FileDownload;

public interface FileService {

	FileDownload download(String mediaFileId);
}
