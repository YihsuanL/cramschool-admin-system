package com.gtalent.project.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

@Document(indexName = "students_search")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class StudentDoc {
    @Id
    private Long id;
    @Field(type = FieldType.Text)
    private String name;
    @Field(type = FieldType.Keyword)
    private String schoolName;
    @Field(type = FieldType.Keyword)
    private String gradeLevel;
    @Field(type = FieldType.Keyword)
    private String parentPhone;
    @Field(type = FieldType.Text)
    private String parentName;
    @Field(type = FieldType.Keyword)
    private String status;
}
