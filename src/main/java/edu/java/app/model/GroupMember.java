package edu.java.app.model;
public class GroupMember {
    private String fullName; private String birthDate; private String role;
    public GroupMember(String fullName,String birthDate,String role){this.fullName=fullName;this.birthDate=birthDate;this.role=role;}
    public String getFullName(){return fullName;} public String getBirthDate(){return birthDate;} public String getRole(){return role;}
}
