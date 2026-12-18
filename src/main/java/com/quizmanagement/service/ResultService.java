package com.quizmanagement.service;
import com.quizmanagement.model.*;
import com.quizmanagement.repository.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;
import static com.quizmanagement.repository.Database.*;
public final class ResultService {
 private final Database db;
 public ResultService(Database db){this.db=db;}
 public static int score(Quiz quiz,Map<Long,Integer> answers){return quiz.questions().stream().filter(q->q.checkAnswer(answers.get(q.getId()))).mapToInt(Question::getMarks).sum();}
 public long submit(User user,Quiz quiz,Map<Long,Integer> answers){
  if(user==null||user.isAdmin())throw new IllegalArgumentException("Student access required.");
  try(Connection c=db.open()){c.setAutoCommit(false);try{
   long id=insert(c,"INSERT INTO attempts(user_id,quiz_title,score,total,submitted) VALUES(?,?,?,?,?)",user.getId(),quiz.title(),score(quiz,answers),quiz.totalMarks(),LocalDateTime.now().withNano(0).toString().replace('T',' '));
   for(Question q:quiz.questions()){Integer a=answers.get(q.getId());String selected=a==null?"Unanswered":q.getOptions().get(a);
    execute(c,"INSERT INTO answers(attempt_id,question_text,selected_text,correct_text,earned,marks) VALUES(?,?,?,?,?,?)",id,q.getText(),selected,q.getOptions().get(q.getCorrect()),q.checkAnswer(a)?q.getMarks():0,q.getMarks());}
   c.commit();return id;
  }catch(Exception e){c.rollback();throw e;}}catch(SQLException e){throw failure(e);}
 }
 public List<Result> history(User user){
  try(Connection c=db.open();PreparedStatement p=c.prepareStatement("SELECT a.*,u.name FROM attempts a JOIN users u ON u.id=a.user_id"+(user.isAdmin()?"":" WHERE a.user_id=?")+" ORDER BY a.id DESC")){
   if(!user.isAdmin())p.setLong(1,user.getId());List<Result> list=new ArrayList<>();try(ResultSet r=p.executeQuery()){while(r.next())list.add(new Result(r.getLong("id"),r.getString("name"),r.getString("quiz_title"),r.getInt("score"),r.getInt("total"),r.getString("submitted")));}return list;
  }catch(SQLException e){throw failure(e);}
 }
 public String review(User user,long id){
  Result result=history(user).stream().filter(r->r.id()==id).findFirst().orElseThrow(()->new IllegalArgumentException("Result not found."));
  StringBuilder text=new StringBuilder(result.toString()+"\n\n");
  try(Connection c=db.open();PreparedStatement p=c.prepareStatement("SELECT * FROM answers WHERE attempt_id=? ORDER BY id")){p.setLong(1,id);try(ResultSet r=p.executeQuery()){int i=1;while(r.next())text.append(i++).append(". ").append(r.getString("question_text")).append("\nYour answer: ").append(r.getString("selected_text")).append("\nCorrect answer: ").append(r.getString("correct_text")).append("\nMarks: ").append(r.getInt("earned")).append("/").append(r.getInt("marks")).append("\n\n");}return text.toString();}catch(SQLException e){throw failure(e);}
 }
}
