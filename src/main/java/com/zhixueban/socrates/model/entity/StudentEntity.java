package com.zhixueban.socrates.model.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;

/**
 * 学生实体。
 *
 * @author Codex
 * @since 0.0.1
 */
@Table("student")
public class StudentEntity extends BaseEntity {

    /**
     * 学生编号。
     */
    @Column("student_no")
    private String studentNo;

    /**
     * 学生姓名。
     */
    @Column("student_name")
    private String studentName;

    /**
     * 年级标识。
     */
    @Column("grade_level")
    private String gradeLevel;

    /**
     * 物理基础水平。
     */
    @Column("physics_level")
    private String physicsLevel;

    /**
     * 账户状态。
     */
    @Column("account_status")
    private String accountStatus;

    public String getStudentNo() {
        return studentNo;
    }

    public void setStudentNo(String studentNo) {
        this.studentNo = studentNo;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getGradeLevel() {
        return gradeLevel;
    }

    public void setGradeLevel(String gradeLevel) {
        this.gradeLevel = gradeLevel;
    }

    public String getPhysicsLevel() {
        return physicsLevel;
    }

    public void setPhysicsLevel(String physicsLevel) {
        this.physicsLevel = physicsLevel;
    }

    public String getAccountStatus() {
        return accountStatus;
    }

    public void setAccountStatus(String accountStatus) {
        this.accountStatus = accountStatus;
    }
}
