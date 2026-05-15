package com.proctorguard.ai.util;

import com.proctorguard.ai.dto.QuestionCreateRequest;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Component
public class ExcelQuestionParser {

    public List<QuestionCreateRequest> parse(MultipartFile file) throws IOException {
        List<QuestionCreateRequest> questions = new ArrayList<>();
        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }
                questions.add(new QuestionCreateRequest(
                        getString(row, 0),
                        getString(row, 1),
                        getString(row, 2),
                        getString(row, 3),
                        getString(row, 4),
                        getString(row, 5).toUpperCase()
                ));
            }
        }
        return questions;
    }

    private String getString(Row row, int index) {
        if (row.getCell(index) == null) {
            return "";
        }
        return row.getCell(index).toString().trim();
    }
}
