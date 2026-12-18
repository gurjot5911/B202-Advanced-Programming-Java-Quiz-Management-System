package com.quizmanagement.service;
import com.quizmanagement.model.*;
import com.quizmanagement.repository.*;
import java.util.*;
public final class QuizService{
 private final QuizRepository repo;
 public QuizService(QuizRepository repo){this.repo=repo;}
 public static void requireAdmin(User user){if(user==null||!user.isAdmin())throw new IllegalArgumentException("Administrator access required.");}
 public long save(User user,long id,String title,String category,int minutes,boolean published){
  requireAdmin(user);
  if(title.isBlank()||title.length()>120)throw new IllegalArgumentException("Quiz title is required (maximum 120 characters).");
  if(category==null||!repo.categories().contains(category))throw new IllegalArgumentException("Choose a category.");
  if(minutes<1||minutes>180)throw new IllegalArgumentException("Duration must be 1–180 minutes.");
  if(published&&(id==0||repo.findById(id).questions().isEmpty()))throw new IllegalArgumentException("Add questions before publishing.");
  return repo.save(id,title.strip(),category,minutes,published);
 }
 public Quiz start(User user,long id){
  if(user==null||user.isAdmin())throw new IllegalArgumentException("Sign in as a student to attempt quizzes.");
  Quiz q=repo.findById(id);
  if(!q.published()||q.questions().isEmpty())throw new IllegalArgumentException("This quiz is not available.");
  List<Question> shuffled=new ArrayList<>(q.questions());Collections.shuffle(shuffled);
  return new Quiz(q.id(),q.title(),q.category(),q.minutes(),true,shuffled);
 }
 public void question(User user,long quiz,Question question){requireAdmin(user);repo.saveQuestion(quiz,question);}
 public void deleteQuestion(User user,long id){requireAdmin(user);repo.deleteQuestion(id);}
 public void delete(User user,long id){requireAdmin(user);repo.delete(id);}
 public void category(User user,String old,String name){
  requireAdmin(user);if(name==null||name.isBlank()||name.length()>60)throw new IllegalArgumentException("Category name is required (maximum 60 characters).");
  if(old==null)repo.addCategory(name.strip());else repo.renameCategory(old,name.strip());
 }
 public void deleteCategory(User user,String name){requireAdmin(user);repo.deleteCategory(name);}
}
