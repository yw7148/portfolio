DECLARE
    message_type user_tab_columns.data_type%TYPE;
    staging_nullable user_tab_columns.nullable%TYPE;
BEGIN
    -- Oracle commits DDL implicitly. Inspect the columns so a retry after Flyway repair can resume.
    SELECT MAX(CASE WHEN column_name = 'MESSAGE' THEN data_type END),
           MAX(CASE WHEN column_name = 'MESSAGE_CLOB' THEN nullable END)
    INTO message_type, staging_nullable
    FROM user_tab_columns
    WHERE table_name = 'CONTACT'
      AND column_name IN ('MESSAGE', 'MESSAGE_CLOB');

    IF message_type = 'CLOB' THEN
        RETURN;
    END IF;

    IF message_type = 'VARCHAR2' THEN
        IF staging_nullable IS NULL THEN
            EXECUTE IMMEDIATE 'ALTER TABLE contact ADD (message_clob CLOB)';
            staging_nullable := 'Y';
        END IF;

        EXECUTE IMMEDIATE 'UPDATE contact SET message_clob = TO_CLOB(message)';
        IF staging_nullable = 'Y' THEN
            EXECUTE IMMEDIATE 'ALTER TABLE contact MODIFY (message_clob NOT NULL)';
        END IF;

        EXECUTE IMMEDIATE 'ALTER TABLE contact DROP COLUMN message';
    END IF;

    EXECUTE IMMEDIATE 'ALTER TABLE contact RENAME COLUMN message_clob TO message';
END;
/
