package com.ucsm.conecta.ucsmconecta.participantcongress.application

import com.ucsm.conecta.ucsmconecta.participantcongress.api.dto.ImportJobResponse
import org.springframework.stereotype.Component
import java.util.concurrent.ConcurrentHashMap

@Component
class ImportJobManager {

    private val jobs = ConcurrentHashMap<String, ImportJobResponse>()

    fun saveJob(job: ImportJobResponse) {
        jobs[job.jobId] = job
    }

    fun getJob(jobId: String): ImportJobResponse? {
        return jobs[jobId]
    }

    fun updateJob(jobId: String, transform: (ImportJobResponse) -> ImportJobResponse): ImportJobResponse? {
        return jobs.computeIfPresent(jobId) { _, current -> transform(current) }
    }
}
