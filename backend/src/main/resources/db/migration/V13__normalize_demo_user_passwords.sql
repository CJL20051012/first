UPDATE t_user
SET
  password = '$2a$10$84bw/OQCwr9BwXluJn.VYOBgB6uicPP1gcQPHfwDXL50ww0EwDtU6',
  update_time = NOW()
WHERE username IN ('lin.jingyan', 'zhou.chen');
