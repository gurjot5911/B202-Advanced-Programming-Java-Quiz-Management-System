package com.quizmanagement.model;
import java.util.List;
public final class TrueFalseQuestion extends Question{
 public TrueFalseQuestion(long id,String text,int correct,int marks){super(id,text,List.of("True","False"),correct,marks);}
 @Override public boolean checkAnswer(Integer answer){return answer!=null&&answer>=0&&answer<=1&&answer==getCorrect();}
 @Override public String getType(){return "TRUE_FALSE";}
}
