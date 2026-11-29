package com.gtalent.project.repository;

import com.gtalent.project.model.StudentDoc;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StudentEsRepository extends ElasticsearchRepository<StudentDoc, Long> {
}
