package com.example.quiz.entity;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "questions")
public class QuestionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "test_id", nullable = false)
    private TestEntity test;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String text;

    @Column(name = "order_num", nullable = false)
    private Integer orderNum;

    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<OptionEntity> options = new ArrayList<>();

    public Long getId() { return id; }
    public TestEntity getTest() { return test; }
    public void setTest(TestEntity test) { this.test = test; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public Integer getOrderNum() { return orderNum; }
    public void setOrderNum(Integer orderNum) { this.orderNum = orderNum; }
    public List<OptionEntity> getOptions() { return options; }
}
