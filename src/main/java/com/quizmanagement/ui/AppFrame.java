package com.quizmanagement.ui;

import com.quizmanagement.model.*;
import com.quizmanagement.repository.*;
import com.quizmanagement.service.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

/** Swing presentation; scoring, authentication and SQL live in separate layers. */
public final class AppFrame extends JFrame {
 private final UserService users; private final QuizRepository quizzes;
 private final QuizService service; private final ResultService results;
 private User user; private boolean attempting;
 public AppFrame(Database db){
  super("Quiz Management System");
  users=new UserService(db);quizzes=new QuizRepository(db);service=new QuizService(quizzes);results=new ResultService(db);
  setSize(1080,740);setMinimumSize(new Dimension(850,620));setLocationRelativeTo(null);
  setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
  addWindowListener(new WindowAdapter(){public void windowClosing(WindowEvent e){if(!attempting||confirm("Leave this quiz? Unsaved answers will be lost."))dispose();}});
  login();
 }
 private void run(Runnable action){try{action.run();}catch(Exception e){JOptionPane.showMessageDialog(this,e.getMessage(),"Unable to complete action",JOptionPane.ERROR_MESSAGE);}}
 private JButton button(String text,Runnable action){JButton b=new JButton(text);b.addActionListener(e->run(action));return b;}
 private JPanel row(Component... components){JPanel p=new JPanel(new FlowLayout(FlowLayout.LEFT,10,8));for(Component c:components)p.add(c);return p;}
 private JPanel page(String title,String subtitle){
  JPanel p=new JPanel(new BorderLayout(12,16));p.setBorder(BorderFactory.createEmptyBorder(24,28,24,28));
  JPanel h=new JPanel(new GridLayout(0,1,0,8));JLabel t=new JLabel(title);t.setFont(t.getFont().deriveFont(Font.BOLD,27f));h.add(t);h.add(new JLabel(subtitle));p.add(h,BorderLayout.NORTH);return p;
 }
 private void showPage(JPanel p){setContentPane(p);revalidate();repaint();}
 private JPanel form(){JPanel p=new JPanel(new GridLayout(0,2,12,12));return p;}
 private void field(JPanel p,String label,Component component){p.add(new JLabel(label));p.add(component);}
 private boolean confirm(String text){return JOptionPane.showConfirmDialog(this,text,"Confirm",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION;}
 private boolean accept(String title,JPanel form){return JOptionPane.showConfirmDialog(this,form,title,JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)==JOptionPane.OK_OPTION;}
 private <T> T selected(JList<T> list){T v=list.getSelectedValue();if(v==null)throw new IllegalArgumentException("Select an item first.");return v;}
 private void login(){
  user=null;attempting=false;
  JPanel p=page("Quiz Management System","Learn, practise and track your progress.");
  JPanel f=form();JTextField username=new JTextField(22);JPasswordField password=new JPasswordField(22);
  field(f,"Username",username);field(f,"Password",password);
  JPanel center=new JPanel(new GridBagLayout());center.add(f);p.add(center);
  p.add(row(button("Sign in",()->{char[] secret=password.getPassword();try{user=users.login(username.getText(),secret);dashboard();}finally{Arrays.fill(secret,'\0');password.setText("");}}),
   button(users.needsAdmin()?"Set up administrator":"Register student",()->register(users.needsAdmin()))),BorderLayout.SOUTH);showPage(p);
 }
 private void register(boolean admin){
  JPanel f=form();JTextField name=new JTextField(20),username=new JTextField();JPasswordField password=new JPasswordField(),repeat=new JPasswordField();
  field(f,"Full name",name);field(f,"Username",username);field(f,"Password (8+ characters)",password);field(f,"Confirm password",repeat);
  if(accept(admin?"Create first administrator":"Student registration",f)){
   char[] a=password.getPassword(),b=repeat.getPassword();try{if(!Arrays.equals(a,b))throw new IllegalArgumentException("Passwords do not match.");users.register(name.getText(),username.getText(),a,admin);JOptionPane.showMessageDialog(this,"Account created. You can now sign in.");login();}finally{Arrays.fill(a,'\0');Arrays.fill(b,'\0');}
  }
 }
 private void dashboard(){
  JPanel p=page(user.isAdmin()?"Admin dashboard":"Student dashboard","Welcome, "+user.getName()+"  \u2022  "+(user.isAdmin()?"Create quizzes and follow student progress.":"Choose a quiz or review your previous attempts."));
  JTabbedPane tabs=new JTabbedPane();tabs.addTab("Quizzes",quizPanel());if(user.isAdmin())tabs.addTab("Categories",categoryPanel());tabs.addTab(user.isAdmin()?"Student results":"Attempt history",historyPanel());
  p.add(tabs);p.add(row(button("Refresh",this::dashboard),button("Log out",this::login)),BorderLayout.SOUTH);showPage(p);
 }
 private JPanel quizPanel(){
  JPanel p=new JPanel(new BorderLayout(8,8));
  JComboBox<String> filter=new JComboBox<>();filter.addItem("All categories");quizzes.categories().forEach(filter::addItem);
  DefaultListModel<Quiz> model=new DefaultListModel<>();JList<Quiz> list=new JList<>(model);list.setFixedCellHeight(48);list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
  Runnable refresh=()->{model.clear();quizzes.findAll().stream().filter(q->user.isAdmin()||q.published()).filter(q->filter.getSelectedIndex()==0||q.category().equals(filter.getSelectedItem())).forEach(model::addElement);};
  filter.addActionListener(e->run(refresh));refresh.run();p.add(row(new JLabel("Category"),filter),BorderLayout.NORTH);p.add(new JScrollPane(list));
  if(user.isAdmin())p.add(row(button("Create quiz",()->editQuiz(null)),button("Edit quiz",()->editQuiz(selected(list))),button("Questions",()->questions(selected(list).id())),button("Delete quiz",()->{Quiz q=selected(list);if(confirm("Delete "+q.title()+" and its questions? Saved results will remain.")){service.delete(user,q.id());dashboard();}})),BorderLayout.SOUTH);
  else p.add(row(button("Start quiz",()->{Quiz q=selected(list);if(confirm("Start "+q.title()+"? You have "+q.minutes()+" minutes. The timer submits automatically."))attempt(service.start(user,q.id()));})),BorderLayout.SOUTH);
  return p;
 }
 private void editQuiz(Quiz q){
  JPanel f=form();JTextField title=new JTextField(q==null?"":q.title(),25);JComboBox<String> category=new JComboBox<>(quizzes.categories().toArray(String[]::new));
  JSpinner minutes=new JSpinner(new SpinnerNumberModel(q==null?10:q.minutes(),1,180,1));JCheckBox published=new JCheckBox("Available to students",q!=null&&q.published());
  if(q!=null)category.setSelectedItem(q.category());field(f,"Title",title);field(f,"Category",category);field(f,"Duration (minutes)",minutes);field(f,"Published (requires questions)",published);
  if(accept(q==null?"Create draft quiz":"Edit quiz",f)){try{minutes.commitEdit();}catch(java.text.ParseException e){throw new IllegalArgumentException("Enter valid minutes.");}service.save(user,q==null?0:q.id(),title.getText(),(String)category.getSelectedItem(),(int)minutes.getValue(),published.isSelected());dashboard();}
 }
 private JPanel categoryPanel(){
  JPanel p=new JPanel(new BorderLayout());JList<String> list=new JList<>(quizzes.categories().toArray(String[]::new));list.setFixedCellHeight(36);p.add(new JScrollPane(list));
  p.add(row(button("Add category",()->{String name=JOptionPane.showInputDialog(this,"Category name");if(name!=null){service.category(user,null,name);dashboard();}}),button("Rename",()->{String old=selected(list),name=JOptionPane.showInputDialog(this,"New name",old);if(name!=null){service.category(user,old,name);dashboard();}}),button("Delete",()->{String name=selected(list);if(confirm("Delete category "+name+"?")){service.deleteCategory(user,name);dashboard();}})),BorderLayout.SOUTH);return p;
 }
 private void questions(long id){
  Quiz quiz=quizzes.findById(id);JPanel p=page(quiz.title(),"Add multiple-choice or true/false questions. Publish the quiz from Edit quiz when ready.");
  JList<Question> list=new JList<>(quiz.questions().toArray(Question[]::new));list.setFixedCellHeight(46);p.add(new JScrollPane(list));
  p.add(row(button("Add question",()->editQuestion(id,null)),button("Edit question",()->editQuestion(id,selected(list))),button("Delete question",()->{Question q=selected(list);if(confirm("Delete this question?")){service.deleteQuestion(user,q.getId());questions(id);}}),button("Back",this::dashboard)),BorderLayout.SOUTH);showPage(p);
 }
 private void editQuestion(long quizId,Question q){
  JPanel f=form();JComboBox<String> type=new JComboBox<>(new String[]{"MCQ","TRUE_FALSE"});if(q!=null)type.setSelectedItem(q.getType());
  JTextArea text=new JTextArea(q==null?"":q.getText(),4,30);text.setLineWrap(true);text.setWrapStyleWord(true);
  JTextField[] options=new JTextField[4];for(int i=0;i<4;i++)options[i]=new JTextField(q!=null&&i<q.getOptions().size()?q.getOptions().get(i):"");
  JComboBox<String> correct=new JComboBox<>();JSpinner marks=new JSpinner(new SpinnerNumberModel(q==null?1:q.getMarks(),1,100,1));
  Runnable toggle=()->{boolean mcq=type.getSelectedIndex()==0;correct.removeAllItems();for(int i=0;i<(mcq?4:2);i++)correct.addItem(mcq?"Option "+(i+1):i==0?"True":"False");for(JTextField o:options)o.setEnabled(mcq);};
  type.addActionListener(e->toggle.run());toggle.run();if(q!=null)correct.setSelectedIndex(q.getCorrect());
  field(f,"Type",type);field(f,"Question",new JScrollPane(text));for(int i=0;i<4;i++)field(f,"Option "+(i+1)+" (MCQ only)",options[i]);field(f,"Correct answer",correct);field(f,"Marks",marks);
  if(accept(q==null?"Add question":"Edit question",f)){
   try{marks.commitEdit();}catch(java.text.ParseException e){throw new IllegalArgumentException("Enter valid marks.");}
   Question value=type.getSelectedIndex()==0?new MCQQuestion(q==null?0:q.getId(),text.getText(),Arrays.stream(options).map(o->o.getText().strip()).toList(),correct.getSelectedIndex(),(int)marks.getValue()):new TrueFalseQuestion(q==null?0:q.getId(),text.getText(),correct.getSelectedIndex(),(int)marks.getValue());
   service.question(user,quizId,value);questions(quizId);
  }
 }
 private JPanel historyPanel(){
  JPanel p=new JPanel(new BorderLayout());JList<Result> list=new JList<>(results.history(user).toArray(Result[]::new));list.setFixedCellHeight(42);p.add(new JScrollPane(list));p.add(row(button("Review answers",()->review(selected(list).id()))),BorderLayout.SOUTH);return p;
 }
 private void review(long id){JTextArea text=new JTextArea(results.review(user,id),25,75);text.setEditable(false);text.setLineWrap(true);text.setWrapStyleWord(true);text.setCaretPosition(0);JOptionPane.showMessageDialog(this,new JScrollPane(text),"Attempt review",JOptionPane.PLAIN_MESSAGE);}
 private void attempt(Quiz quiz){attempting=true;new AttemptView(quiz).render();}
 private final class AttemptView{
  final Quiz quiz;final Map<Long,Integer> answers=new HashMap<>();final long deadline;final javax.swing.Timer timer;
  int index;boolean submitted;JLabel clock=new JLabel();JPanel body=new JPanel(new BorderLayout());
  AttemptView(Quiz quiz){this.quiz=quiz;deadline=System.nanoTime()+quiz.minutes()*60L*1_000_000_000L;timer=new javax.swing.Timer(250,e->tick());timer.start();}
  void tick(){if(!isDisplayable()){timer.stop();return;}long seconds=Math.max(0,(deadline-System.nanoTime()+999_999_999)/1_000_000_000);clock.setText(String.format("Time remaining  %02d:%02d",seconds/60,seconds%60));if(seconds==0&&!submitted){timer.stop();run(()->finish(false));}}
  void render(){
   JPanel p=page(quiz.title(),"Question "+(index+1)+" of "+quiz.questions().size()+"  \u2022  Answered "+answers.size()+"  \u2022  You can revisit questions before submitting.");
   Question q=quiz.questions().get(index);JPanel content=new JPanel(new BorderLayout(12,20));JTextArea prompt=new JTextArea(q.getText()+"\n\n"+q.getMarks()+" marks");prompt.setFont(prompt.getFont().deriveFont(20f));prompt.setEditable(false);prompt.setLineWrap(true);prompt.setWrapStyleWord(true);prompt.setRows(5);content.add(new JScrollPane(prompt),BorderLayout.NORTH);
   JPanel choices=new JPanel(new GridLayout(0,1,8,8));ButtonGroup group=new ButtonGroup();
   for(int i=0;i<q.getOptions().size();i++){final int answer=i;JRadioButton b=new JRadioButton(q.getOptions().get(i));b.setFont(b.getFont().deriveFont(17f));b.setSelected(Objects.equals(answers.get(q.getId()),i));b.addActionListener(e->{if(System.nanoTime()<deadline)answers.put(q.getId(),answer);});group.add(b);choices.add(b);}
   content.add(choices);content.add(clock,BorderLayout.SOUTH);p.add(content);
   JButton previous=button("Previous",()->{index--;render();}),next=button("Next",()->{index++;render();});previous.setEnabled(index>0);next.setEnabled(index<quiz.questions().size()-1);
   p.add(row(previous,next,button("Submit quiz",()->finish(true)),button("Abandon",()->{if(confirm("Discard this attempt?")){timer.stop();attempting=false;dashboard();}})),BorderLayout.SOUTH);showPage(p);tick();
  }
  void finish(boolean ask){
   if(submitted)return;
   if(ask&&!confirm("Submit answers? "+(quiz.questions().size()-answers.size())+" question(s) unanswered."))return;
   if(submitted)return;
   long id=results.submit(user,quiz,answers);submitted=true;timer.stop();attempting=false;dashboard();review(id);
  }
 }
}
