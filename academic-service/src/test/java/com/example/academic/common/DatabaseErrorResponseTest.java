package com.example.academic.common;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
class DatabaseErrorResponseTest {
 @Test void databaseErrorsDoNotBecomeAuthenticationErrorsOrExposeSql(){var result=new GlobalExceptionHandler().database(new DataAccessResourceFailureException("SELECT private_data FROM internal_table"));assertEquals(500,result.getStatusCode().value());assertFalse(result.getBody().toString().contains("private_data"));}
}
