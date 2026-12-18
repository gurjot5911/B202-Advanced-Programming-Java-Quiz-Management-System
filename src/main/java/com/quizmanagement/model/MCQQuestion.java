package com.quizmanagement.model;
import java.util.List;
public final class MCQQuestion extends Question{
 public MCQQuestion(long id,String text,List<String> options,int correct,int marks){super(id,text,options,correct,marks);if(options.size()!=4)throw new IllegalArgumentException("Multiple choice requires four options.");}
 @Override public boolean checkAnswer(Integer answer){return answer!=null&&answer==getCorrect();}
 @Override public String getType(){return "MCQ";}
}
