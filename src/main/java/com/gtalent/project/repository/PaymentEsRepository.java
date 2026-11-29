package com.gtalent.project.repository;

import com.gtalent.project.model.PaymentDoc;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PaymentEsRepository extends ElasticsearchRepository<PaymentDoc, Long> {
}
