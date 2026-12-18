package com.quizmanagement.repository;
import com.quizmanagement.model.*;
import java.sql.*;
import java.util.*;
import static com.quizmanagement.repository.Database.*;

public final class QuizRepository implements Repository<Quiz>{
 private final Database db;
 public QuizRepository(Database db){this.db=db;}
 public List<Quiz> findAll(){
  try(Connection c=db.open();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT q.*,c.name category FROM quizzes q JOIN categories c ON c.id=q.category_id ORDER BY q.id DESC")){
   List<Quiz> list=new ArrayList<>();while(r.next())list.add(new Quiz(r.getLong("id"),r.getString("title"),r.getString("category"),r.getInt("minutes"),r.getBoolean("published"),questions(c,r.getLong("id"))));return list;
  }catch(SQLException e){throw failure(e);}
 }
 public Quiz findById(long id){return findAll().stream().filter(q->q.id()==id).findFirst().orElseThrow(()->new IllegalArgumentException("Quiz no longer exists."));}
 private List<Question> questions(Connection c,long id)throws SQLException{
  List<Question> list=new ArrayList<>();try(PreparedStatement p=c.prepareStatement("SELECT * FROM questions WHERE quiz_id=? ORDER BY id")){p.setLong(1,id);try(ResultSet r=p.executeQuery()){while(r.next()){
   List<String> options=new ArrayList<>();int correct=0;
   try(PreparedStatement o=c.prepareStatement("SELECT * FROM options WHERE question_id=? ORDER BY position")){o.setLong(1,r.getLong("id"));try(ResultSet a=o.executeQuery()){while(a.next()){if(a.getBoolean("correct"))correct=options.size();options.add(a.getString("text"));}}}
   list.add(r.getString("type").equals("MCQ")?new MCQQuestion(r.getLong("id"),r.getString("text"),options,correct,r.getInt("marks")):new TrueFalseQuestion(r.getLong("id"),r.getString("text"),correct,r.getInt("marks")));
  }}}return list;
 }
 public List<String> categories(){try(Connection c=db.open();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT name FROM categories ORDER BY name")){List<String> list=new ArrayList<>();while(r.next())list.add(r.getString(1));return list;}catch(SQLException e){throw failure(e);}}
 public void addCategory(String name){try(Connection c=db.open()){execute(c,"INSERT INTO categories(name) VALUES(?)",name);}catch(SQLException e){throw failure(e);}}
 public void renameCategory(String old,String name){try(Connection c=db.open()){execute(c,"UPDATE categories SET name=? WHERE name=?",name,old);}catch(SQLException e){throw failure(e);}}
 public void deleteCategory(String name){try(Connection c=db.open()){execute(c,"DELETE FROM categories WHERE name=?",name);}catch(SQLException e){throw new IllegalArgumentException("A category used by a quiz cannot be deleted.",e);}}
 public long save(long id,String title,String category,int minutes,boolean published){
  try(Connection c=db.open()){
   if(id==0)return insert(c,"INSERT INTO quizzes(title,category_id,minutes,published) VALUES(?,(SELECT id FROM categories WHERE name=?),?,?)",title,category,minutes,published);
   execute(c,"UPDATE quizzes SET title=?,category_id=(SELECT id FROM categories WHERE name=?),minutes=?,published=? WHERE id=?",title,category,minutes,published,id);return id;
  }catch(SQLException e){throw failure(e);}
 }
 public void delete(long id){try(Connection c=db.open()){execute(c,"DELETE FROM quizzes WHERE id=?",id);}catch(SQLException e){throw failure(e);}}
 public void saveQuestion(long quizId,Question q){
  try(Connection c=db.open()){c.setAutoCommit(false);try{
   long id=q.getId();
   if(id==0)id=insert(c,"INSERT INTO questions(quiz_id,text,type,marks) VALUES(?,?,?,?)",quizId,q.getText(),q.getType(),q.getMarks());
   else{execute(c,"UPDATE questions SET text=?,type=?,marks=? WHERE id=? AND quiz_id=?",q.getText(),q.getType(),q.getMarks(),id,quizId);execute(c,"DELETE FROM options WHERE question_id=?",id);}
   for(int i=0;i<q.getOptions().size();i++)execute(c,"INSERT INTO options(question_id,position,text,correct) VALUES(?,?,?,?)",id,i,q.getOptions().get(i),i==q.getCorrect());
   c.commit();
  }catch(SQLException e){c.rollback();throw e;}}catch(SQLException e){throw failure(e);}
 }
 public void deleteQuestion(long id){try(Connection c=db.open()){c.setAutoCommit(false);try{
  execute(c,"UPDATE quizzes SET published=0 WHERE id=(SELECT quiz_id FROM questions WHERE id=?) AND (SELECT COUNT(*) FROM questions WHERE quiz_id=(SELECT quiz_id FROM questions WHERE id=?))=1",id,id);
  execute(c,"DELETE FROM questions WHERE id=?",id);c.commit();
 }catch(SQLException e){c.rollback();throw e;}}catch(SQLException e){throw failure(e);}}
}
