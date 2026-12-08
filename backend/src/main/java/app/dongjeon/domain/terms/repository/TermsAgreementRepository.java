package app.dongjeon.domain.terms.repository;

import app.dongjeon.domain.terms.entity.TermsAgreement;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TermsAgreementRepository extends JpaRepository<TermsAgreement, Integer> {
}
