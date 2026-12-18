package com.quizmanagement.model;
import java.util.List;
public abstract class Question {
 private final long id; private final String text; private final List<String> options; private final int correct,marks;
 protected Question(long id,String text,List<String> options,int correct,int marks){
  if(text==null||text.isBlank()||text.length()>2000)throw new IllegalArgumentException("Question text is required (maximum 2000 characters).");
  if(options==null||options.size()<2||options.stream().anyMatch(s->s==null||s.isBlank())||options.stream().distinct().count()!=options.size())throw new IllegalArgumentException("Provide distinct, non-empty options.");
  if(correct<0||correct>=options.size()||marks<1||marks>100)throw new IllegalArgumentException("Select a correct answer and marks from 1 to 100.");
  this.id=id;this.text=text.strip();this.options=List.copyOf(options);this.correct=correct;this.marks=marks;
 }
 public long getId(){return id;} public String getText(){return text;} public List<String> getOptions(){return options;}
 public int getCorrect(){return correct;} public int getMarks(){return marks;}
 public abstract boolean checkAnswer(Integer answer);
 public abstract String getType();
 @Override public String toString(){return getType()+" | "+text+" ("+marks+" marks)";}
}
