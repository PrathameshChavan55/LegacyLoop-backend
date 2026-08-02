package com.legacyloop.core.mapper;

import com.legacyloop.core.dto.response.*;
import com.legacyloop.core.entity.*;
import com.legacyloop.core.util.SkillUtil;
import org.springframework.stereotype.Component;

/**
 * Hand-written rather than MapStruct: nearly every field here needs a transform
 * (CSV to list, enum to string, lazy association to a flat id), so generated mapping code
 * would be mostly @Mapping expressions anyway.
 */
@Component
public class CoreMapper {

    public CompanyResponse toResponse(Company company) {
        if (company == null) {
            return null;
        }
        return new CompanyResponse(company.getId(), company.getName(), company.getIndustry(),
                company.getWebsite(), company.getLogoUrl(), company.getDescription(),
                company.getLocation(), company.isVerified());
    }

    public JobResponse toResponse(Job job, boolean alreadyApplied) {
        if (job == null) {
            return null;
        }
        return new JobResponse(
                job.getId(),
                job.getTitle(),
                toResponse(job.getCompany()),
                job.getPostedByUserId(),
                null,                       // filled in by the service via UserLookupService
                job.getDescription(),
                SkillUtil.toList(job.getRequiredSkills()),
                job.getLocation(),
                job.getEmploymentType(),
                job.getSalaryMin(),
                job.getSalaryMax(),
                job.getExperienceYears(),
                job.getReferralSlots(),
                job.getReferralSlotsUsed(),
                job.getStatus().name(),
                job.getApplicationDeadline(),
                job.getApplicationCount(),
                alreadyApplied,
                job.getCreatedAt());
    }

    public ApplicationResponse toResponse(Application application) {
        if (application == null) {
            return null;
        }
        Job job = application.getJob();
        return new ApplicationResponse(
                application.getId(),
                job == null ? null : job.getId(),
                job == null ? null : job.getTitle(),
                job == null || job.getCompany() == null ? null : job.getCompany().getName(),
                application.getStudentUserId(),
                null,
                application.getResume() == null ? null : application.getResume().getId(),
                application.getStatus().name(),
                application.getCoverNote(),
                application.getAppliedAt(),
                application.getStatusChangedAt(),
                toResponse(application.getAnalysis()));
    }

    public ResumeAnalysisResponse toResponse(ResumeAnalysis analysis) {
        if (analysis == null) {
            return null;
        }
        return new ResumeAnalysisResponse(
                analysis.getId(),
                analysis.getApplication() == null ? null : analysis.getApplication().getId(),
                analysis.getAtsScore(),
                SkillUtil.toList(analysis.getMatchedSkills()),
                SkillUtil.toList(analysis.getMissingSkills()),
                analysis.getSuggestions(),
                analysis.getAiProvider(),
                analysis.getStatus(),
                analysis.getFailureReason(),
                analysis.getCompletedAt());
    }

    public ResumeResponse toResponse(ResumeMetadata resume, String downloadUrl) {
        if (resume == null) {
            return null;
        }
        return new ResumeResponse(
                resume.getId(),
                resume.getFileName(),
                resume.getContentType(),
                resume.getSizeBytes(),
                resume.isPrimaryResume(),
                downloadUrl,
                resume.getExtractedText() == null ? 0 : resume.getExtractedText().length(),
                resume.getCreatedAt());
    }

    public StudentProfileResponse toResponse(StudentProfile profile) {
        if (profile == null) {
            return null;
        }
        return new StudentProfileResponse(
                profile.getId(), profile.getUserId(), profile.getFullName(), profile.getPrn(),
                profile.getBatchId(), SkillUtil.toList(profile.getSkills()), profile.getGithubUrl(),
                profile.getLinkedinUrl(), profile.getEducation(), profile.getProjects(),
                profile.getPrimaryResumeId(), profile.isProfileComplete());
    }

    public AlumniProfileResponse toResponse(AlumniProfile profile) {
        if (profile == null) {
            return null;
        }
        return new AlumniProfileResponse(
                profile.getId(), profile.getUserId(), profile.getFullName(),
                profile.getGraduationYear(), profile.getCompanyName(), profile.getDesignation(),
                SkillUtil.toList(profile.getExpertise()), profile.isMentorshipAvailable(),
                profile.getLinkedinUrl());
    }

    public ReferralResponse toResponse(Referral referral) {
        if (referral == null) {
            return null;
        }
        Application application = referral.getApplication();
        Job job = application == null ? null : application.getJob();
        return new ReferralResponse(
                referral.getId(),
                application == null ? null : application.getId(),
                job == null ? null : job.getId(),
                job == null ? null : job.getTitle(),
                referral.getAlumniUserId(),
                referral.getStudentUserId(),
                referral.getReferralCode(),
                referral.getNote(),
                referral.getGrantedAt());
    }
}
