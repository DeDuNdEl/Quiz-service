package com.example.quiz.entity;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "questions")
public class Question {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "test_id", nullable = false)
    private QuizTest test;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String text;

    @Column(name = "order_num", nullable = false)
    private int orderNum;

    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Option> options = new ArrayList<>();

    public Long getId() { return id; }
    public QuizTest getTest() { return test; }
    public void setTest(QuizTest test) { this.test = test; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public int getOrderNum() { return orderNum; }
    public void setOrderNum(int orderNum) { this.orderNum = orderNum; }
    public List<Option> getOptions() { return options; }
}
