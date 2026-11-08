package com.oopay.domain;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "education_payments")
public class EducationPayment extends BaseEntity {
  private UUID transactionId;

  public UUID getTransactionId() {
    return transactionId;
  }

  public void setTransactionId(UUID value) {
    this.transactionId = value;
  }

  private UUID institutionId;

  public UUID getInstitutionId() {
    return institutionId;
  }

  public void setInstitutionId(UUID value) {
    this.institutionId = value;
  }

  private String studentName;

  public String getStudentName() {
    return studentName;
  }

  public void setStudentName(String value) {
    this.studentName = value;
  }

  private String studentId;

  public String getStudentId() {
    return studentId;
  }

  public void setStudentId(String value) {
    this.studentId = value;
  }

  private String classOrProgram;

  public String getClassOrProgram() {
    return classOrProgram;
  }

  public void setClassOrProgram(String value) {
    this.classOrProgram = value;
  }

  private String term;

  public String getTerm() {
    return term;
  }

  public void setTerm(String value) {
    this.term = value;
  }

  private String feeType;

  public String getFeeType() {
    return feeType;
  }

  public void setFeeType(String value) {
    this.feeType = value;
  }
}
