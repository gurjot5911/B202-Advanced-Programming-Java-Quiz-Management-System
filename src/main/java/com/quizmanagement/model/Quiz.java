package com.quizmanagement.model;
import java.util.List;
public record Quiz(long id,String title,String category,int minutes,boolean published,List<Question> questions){
 public Quiz{questions=List.copyOf(questions);}
 public int totalMarks(){return questions.stream().mapToInt(Question::getMarks).sum();}
 @Override public String toString(){return title+" | "+category+" | "+minutes+" min | "+questions.size()+" questions"+(published?" | Published":" | Draft");}
}
