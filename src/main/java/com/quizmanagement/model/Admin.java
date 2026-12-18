package com.quizmanagement.model;
public final class Admin extends User {
 public Admin(long id,String name){super(id,name);}
 @Override public boolean isAdmin(){return true;}
}
