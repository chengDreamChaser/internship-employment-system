package com.example.internship_system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.internship_system.common.OperatorLog;
import com.example.internship_system.common.Result;
import com.example.internship_system.common.StatusConstants;
import com.example.internship_system.entity.InternshipRecord;
import com.example.internship_system.entity.Student;
import com.example.internship_system.service.InternshipRecordService;
import com.example.internship_system.service.StudentService;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;

/**
 * 实习证明导出（Word）
 */
@RestController
@RequestMapping("/certificate")
public class CertificateController {

    @Autowired
    private InternshipRecordService internshipService;

    @Autowired
    private StudentService studentService;

    @GetMapping("/internship/{id}")
    @OperatorLog(module = "实习管理", action = "导出实习证明")
    public void exportInternship(@PathVariable Long id, HttpServletResponse response) throws IOException {
        InternshipRecord record = internshipService.getById(id);
        if (record == null) {
            writeError(response, "实习记录不存在");
            return;
        }

        Student student = studentService.getOne(new LambdaQueryWrapper<Student>()
                .eq(Student::getStudentNo, record.getStudentNo()));
        String studentName = student != null ? student.getName() : record.getStudentNo();
        String major = student != null && student.getMajor() != null ? student.getMajor() : "";
        String className = student != null && student.getClassName() != null ? student.getClassName() : "";

        XWPFDocument doc = new XWPFDocument();

        // 标题
        XWPFParagraph title = doc.createParagraph();
        title.setAlignment(ParagraphAlignment.CENTER);
        title.setSpacingAfter(400);
        XWPFRun titleRun = title.createRun();
        titleRun.setText("实 习 证 明");
        titleRun.setBold(true);
        titleRun.setFontSize(26);
        titleRun.setFontFamily("宋体");

        // 编号
        XWPFParagraph noPara = doc.createParagraph();
        noPara.setAlignment(ParagraphAlignment.RIGHT);
        XWPFRun noRun = noPara.createRun();
        noRun.setText("编号：SX-" + record.getId());
        noRun.setFontSize(10);
        noRun.setFontFamily("宋体");

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy年MM月dd日");

        // 正文
        XWPFParagraph body = doc.createParagraph();
        body.setAlignment(ParagraphAlignment.BOTH);
        body.setSpacingBefore(200);
        XWPFRun bodyRun = body.createRun();
        bodyRun.setFontSize(14);
        bodyRun.setFontFamily("宋体");
        bodyRun.setText("兹证明 ");
        XWPFRun nameRun = body.createRun();
        nameRun.setText(studentName);
        nameRun.setBold(true);
        nameRun.setFontSize(14);
        nameRun.setFontFamily("宋体");
        bodyRun = body.createRun();
        bodyRun.setFontSize(14);
        bodyRun.setFontFamily("宋体");
        bodyRun.setText("（学号：" + record.getStudentNo()
                + (major.isBlank() ? "" : "，专业：" + major)
                + (className.isBlank() ? "" : "，班级：" + className) + "）");
        bodyRun.addBreak();
        bodyRun.setText("于 " + (record.getStartDate() == null ? "____年__月__日" : record.getStartDate().format(fmt))
                + " 至 " + (record.getEndDate() == null ? "____年__月__日" : record.getEndDate().format(fmt))
                + " 在我单位 " + record.getCompanyName() + " 从事 " + record.getPosition() + " 岗位实习。");
        bodyRun.addBreak();
        bodyRun.setText("实习期间，该同学工作认真负责，遵守单位各项规章制度，实习表现良好。特此证明。");

        // 信息表格
        doc.createParagraph();
        XWPFTable table = doc.createTable(4, 2);
        table.setWidth("100%");
        fillCell(table.getRow(0).getCell(0), "实习单位");
        fillCell(table.getRow(0).getCell(1), record.getCompanyName());
        fillCell(table.getRow(1).getCell(0), "实习岗位");
        fillCell(table.getRow(1).getCell(1), record.getPosition());
        fillCell(table.getRow(2).getCell(0), "实习时间");
        fillCell(table.getRow(2).getCell(1),
                (record.getStartDate() == null ? "-" : record.getStartDate().toString())
                        + " 至 " + (record.getEndDate() == null ? "-" : record.getEndDate().toString()));
        fillCell(table.getRow(3).getCell(0), "审核状态");
        fillCell(table.getRow(3).getCell(1),
                record.getStatus() != null && record.getStatus() == StatusConstants.APPROVED ? "已通过审核" : StatusConstants.label(record.getStatus()));

        // 落款
        doc.createParagraph();
        XWPFParagraph sign = doc.createParagraph();
        sign.setAlignment(ParagraphAlignment.RIGHT);
        XWPFRun signRun = sign.createRun();
        signRun.setFontSize(14);
        signRun.setFontFamily("宋体");
        signRun.setText("实习单位（盖章）：");
        signRun.addBreak();
        signRun.addBreak();
        signRun.setText("        年　　月　　日");

        XWPFParagraph school = doc.createParagraph();
        school.setAlignment(ParagraphAlignment.RIGHT);
        XWPFRun schoolRun = school.createRun();
        schoolRun.setFontSize(12);
        schoolRun.setFontFamily("宋体");
        schoolRun.setText("（本证明由实习就业管理系统于 " +
                java.time.LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) + " 生成）");

        String fileName = URLEncoder.encode("实习证明_" + studentName + "_" + record.getStudentNo(), StandardCharsets.UTF_8)
                .replaceAll("\\+", "%20");
        response.setContentType("application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".docx");
        doc.write(response.getOutputStream());
        doc.close();
    }

    private void fillCell(XWPFTableCell cell, String text) {
        cell.removeParagraph(0);
        XWPFParagraph p = cell.addParagraph();
        XWPFRun run = p.createRun();
        run.setText(text == null ? "" : text);
        run.setFontSize(12);
        run.setFontFamily("宋体");
    }

    private void writeError(HttpServletResponse response, String msg) throws IOException {
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":500,\"msg\":\"" + msg + "\",\"data\":null}");
    }
}
