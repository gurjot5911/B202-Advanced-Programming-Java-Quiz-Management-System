package com.quizmanagement.model;
public final class Student extends User {
 public Student(long id,String name){super(id,name);}
 @Override public boolean isAdmin(){return false;}
}
