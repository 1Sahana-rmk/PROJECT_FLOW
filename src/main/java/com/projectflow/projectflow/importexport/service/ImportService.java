package com.projectflow.projectflow.importexport.service;

import com.projectflow.projectflow.importexport.dto.ImportResult;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

/**
 * Entry point for imports. Deliberately NOT transactional: each attempt is its own transaction
 * (ImportWorker), so a failed attempt is fully rolled back before the next one starts.
 */
@Service
public class ImportService {
    private static final int ATTEMPTS = 3;
    private final ImportWorker worker;

    public ImportService(ImportWorker worker) { this.worker = worker; }

    /**
     * Creates a new project owned by the caller. The name check in the worker is only a first line of
     * defence; if two imports with the same name run at the same moment, the database unique constraint
     * rejects the second one. We then retry: the name is now taken, so it gets a free suffix.
     */
    public ImportResult importProject(String currentEmail, byte[] content) {
        for (int attempt = 1; ; attempt++) {
            try {
                return worker.importOnce(currentEmail, content);
            } catch (DataIntegrityViolationException e) {
                if (attempt >= ATTEMPTS)
                    throw new DataException(409, "The project could not be imported because another import "
                            + "with the same name was running. Please try again");
            }
        }
    }
}
