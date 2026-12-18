package com.quizmanagement.model;
public record Result(long id,String student,String quiz,int score,int total,String submitted){
 public double percentage(){return total==0?0:100.0*score/total;}
 @Override public String toString(){return submitted+" | "+student+" | "+quiz+" | "+score+"/"+total+" ("+String.format("%.1f",percentage())+"%)";}
}
