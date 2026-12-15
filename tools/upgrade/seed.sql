-- Only imported into the fresh disposable database created by infra.sh.
UPDATE user_info SET password=MD5('LocalFixture21') WHERE uuid='1';
INSERT INTO user_info(uuid,username,password,realname) VALUES ('fixture','student',MD5('LocalFixture21'),'测试选手');
INSERT INTO user_role(uid,role_id) VALUES ('fixture',1002);
INSERT INTO problem(id,problem_id,title,author,type,time_limit,memory_limit,auth,case_version,is_upload_case)
VALUES (1000,'P1000','A + B','root',0,500,128,1,'fixture',0),(1001,'P1001','A + B OI','root',1,500,128,1,'fixture',0);
INSERT INTO problem_case(pid,input,output,score) VALUES (1000,'1 2','3',50),(1000,'3 4','7',50),(1001,'1 2','3',50),(1001,'3 4','7',50);
INSERT INTO contest(id,uid,author,title,type,auth,start_time,end_time,duration,seal_rank_time)
VALUES (901,'1','root','ACM fixture',0,0,NOW()-INTERVAL 1 HOUR,NOW()+INTERVAL 1 HOUR,7200,NOW()+INTERVAL 30 MINUTE),
       (902,'1','root','OI fixture',1,0,NOW()-INTERVAL 1 HOUR,NOW()+INTERVAL 1 HOUR,7200,NOW()+INTERVAL 30 MINUTE);
INSERT INTO contest_problem(cid,pid,display_id,display_title) VALUES (901,1000,'A','A + B'),(902,1001,'A','A + B OI');
