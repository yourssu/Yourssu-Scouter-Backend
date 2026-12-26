-- INTERVIEW_LOCATION 추가
ALTER TABLE mail_template_variable
    MODIFY COLUMN variable_type ENUM(
        'PERSON', 'DATE', 'LINK', 'TEXT',
        'APPLICANT', 'PARTNAME',
        'TIME', 'DATETIME', 'INTERVIEW_TIME',
        'INTERVIEW_LOCATION'
        ) NOT NULL;
