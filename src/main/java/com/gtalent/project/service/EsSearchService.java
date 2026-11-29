package com.gtalent.project.service;

import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.QueryBuilders;
import com.gtalent.project.model.PaymentDoc;
import com.gtalent.project.model.StudentDoc;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EsSearchService {

    private final ElasticsearchOperations elasticsearchOperations;

    public List<StudentDoc> searchStudents(String keyword) {
        if (!StringUtils.hasText(keyword)) return Collections.emptyList();
        String clean = keyword.trim();

        Query query = QueryBuilders.bool(b -> {
            b.should(s -> s.match(m -> m.field("name").query(clean).boost(3.0f)));
            b.should(s -> s.wildcard(w -> w.field("name").value("*" + clean + "*").boost(2.0f)));
            b.should(s -> s.wildcard(w -> w.field("parentPhone").value("*" + clean + "*").boost(2.5f)));
            b.should(s -> s.match(m -> m.field("schoolName").query(clean).boost(1.0f)));
            b.minimumShouldMatch("1");
            return b;
        });

        NativeQuery nativeQuery = NativeQuery.builder().withQuery(query).withPageable(PageRequest.of(0, 20)).build();
        SearchHits<StudentDoc> hits = elasticsearchOperations.search(nativeQuery, StudentDoc.class);
        return hits.getSearchHits().stream().map(SearchHit::getContent).toList();
    }

    public List<PaymentDoc> searchPaymentsByLastFive(String lastFive) {
        if (!StringUtils.hasText(lastFive)) return Collections.emptyList();
        String code = lastFive.trim();

        Query query = QueryBuilders.bool(b -> {
            b.should(s -> s.term(t -> t.field("transferLastFive").value(code).boost(3.0f)));
            b.should(s -> s.wildcard(w -> w.field("transferLastFive").value("*" + code + "*").boost(1.5f)));
            b.should(s -> s.match(m -> m.field("note").query(code).boost(1.0f)));
            b.minimumShouldMatch("1");
            return b;
        });

        NativeQuery nativeQuery = NativeQuery.builder().withQuery(query).withPageable(PageRequest.of(0, 10)).build();
        SearchHits<PaymentDoc> hits = elasticsearchOperations.search(nativeQuery, PaymentDoc.class);
        return hits.getSearchHits().stream().map(SearchHit::getContent).toList();
    }
}
