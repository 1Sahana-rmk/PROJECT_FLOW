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
    private final ProjectDataGateway data;

    public ImportService(ImportWorker worker, ProjectDataGateway data) {
        this.worker = worker;
        this.data = data;
    }

    /**
     * Creates a new project owned by the caller.
     * Retried ONLY when the project insert failed because the owner already has a project with that name
     * (two imports of the same name at the same moment): the name is taken now, so the next attempt picks a free one.
     * Every other database rejection (value too long, bad data, a failure on a task or member row) is not retried.
     */
    public ImportResult importProject(String currentEmail, byte[] content) {
        for (int attempt = 1; ; attempt++) {
            try {
                return worker.importOnce(currentEmail, content);
            } catch (ProjectInsertException e) {
                // The failed transaction is already rolled back; this check runs in a fresh one.
                boolean duplicateName = data.ownerHasProjectNamed(e.ownerId(), e.projectName());
                if (!duplicateName) throw rejectedByDatabase();
                if (attempt >= ATTEMPTS)
                    throw new DataException(409, "The project could not be imported because other imports "
                            + "with the same name were running. Please try again");
            } catch (DataIntegrityViolationException e) {
                throw rejectedByDatabase();
            }
        }
    }

    private static DataException rejectedByDatabase() {
        return new DataException(400, "The import could not be saved: the database rejected a value in the file "
                + "(for example a text that is too long, or a duplicate entry). Nothing was imported");
    }
}
