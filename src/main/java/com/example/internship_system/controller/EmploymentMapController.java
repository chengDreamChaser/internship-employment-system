package com.example.internship_system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.internship_system.common.CityUtils;
import com.example.internship_system.common.Result;
import com.example.internship_system.common.StatusConstants;
import com.example.internship_system.entity.Company;
import com.example.internship_system.entity.EmploymentRecord;
import com.example.internship_system.entity.InternshipRecord;
import com.example.internship_system.service.CompanyService;
import com.example.internship_system.service.EmploymentRecordService;
import com.example.internship_system.service.InternshipRecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 就业 / 实习去向地图数据。
 * <p>
 * 城市来源优先级（重要：学生可以自己填写企业库中不存在的企业）：
 * 1. 记录本身填写的城市（学生提交时选择/填写，最准确）
 * 2. 企业库中该企业的城市（企业在库里有维护）
 * 3. 企业名称中包含的城市关键字（兜底推断）
 * 4. 都识别不到的归入「其他」，前端会提示补充城市
 */
@CrossOrigin
@RestController
@RequestMapping("/map")
public class EmploymentMapController {

    @Autowired
    private EmploymentRecordService employmentService;

    @Autowired
    private InternshipRecordService internshipService;

    @Autowired
    private CompanyService companyService;

    /**
     * 就业去向分布
     */
    @GetMapping("/employment")
    public Result<List<Map<String, Object>>> employment() {
        List<EmploymentRecord> records = employmentService.list(new LambdaQueryWrapper<EmploymentRecord>()
                .eq(EmploymentRecord::getStatus, StatusConstants.APPROVED));

        Map<String, Integer> counter = new TreeMap<>();
        int unknown = 0;
        for (EmploymentRecord r : records) {
            String city = resolveCity(r.getCity(), r.getCompanyName());
            if (city == null) {
                unknown++;
            } else {
                counter.merge(city, 1, Integer::sum);
            }
        }
        return Result.success(toResult(counter, unknown));
    }

    /**
     * 实习去向分布
     */
    @GetMapping("/internship")
    public Result<List<Map<String, Object>>> internship() {
        List<InternshipRecord> records = internshipService.list(new LambdaQueryWrapper<InternshipRecord>()
                .eq(InternshipRecord::getStatus, StatusConstants.APPROVED));

        Map<String, Integer> counter = new TreeMap<>();
        int unknown = 0;
        for (InternshipRecord r : records) {
            String city = resolveCity(r.getCity(), r.getCompanyName());
            if (city == null) {
                unknown++;
            } else {
                counter.merge(city, 1, Integer::sum);
            }
        }
        return Result.success(toResult(counter, unknown));
    }

    /**
     * 需要补充城市的数据（地图页可用它提示管理员处理）
     */
    @GetMapping("/missing")
    public Result<Map<String, Object>> missing() {
        List<Map<String, Object>> internMissing = new ArrayList<>();
        List<Map<String, Object>> employMissing = new ArrayList<>();

        for (InternshipRecord r : internshipService.list(new LambdaQueryWrapper<InternshipRecord>()
                .eq(InternshipRecord::getStatus, StatusConstants.APPROVED))) {
            if (resolveCity(r.getCity(), r.getCompanyName()) == null) {
                internMissing.add(brief("实习", r.getStudentNo(), r.getName(), r.getCompanyName(), r.getId()));
            }
        }
        for (EmploymentRecord r : employmentService.list(new LambdaQueryWrapper<EmploymentRecord>()
                .eq(EmploymentRecord::getStatus, StatusConstants.APPROVED))) {
            if (resolveCity(r.getCity(), r.getCompanyName()) == null) {
                employMissing.add(brief("就业", r.getStudentNo(), r.getName(), r.getCompanyName(), r.getId()));
            }
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("internship", internMissing);
        data.put("employment", employMissing);
        data.put("total", internMissing.size() + employMissing.size());
        return Result.success(data);
    }

    /**
     * 解析一条记录的城市：记录城市 → 企业库城市 → 企业名推断
     */
    private String resolveCity(String recordCity, String companyName) {
        // 1. 记录里学生填写的城市
        String normalized = CityUtils.normalize(recordCity);
        if (normalized != null) {
            return normalized;
        }
        // 2. 企业库维护的城市
        if (companyName != null) {
            Company company = companyService.getOne(new LambdaQueryWrapper<Company>()
                    .eq(Company::getCompanyName, companyName)
                    .last("LIMIT 1"));
            if (company != null) {
                String c = CityUtils.normalize(company.getCity());
                if (c != null) {
                    return c;
                }
            }
            // 3. 企业名里含城市关键字（如「北京某某科技」）
            if (CityUtils.isKnown(companyName) || containsKnownCity(companyName)) {
                return CityUtils.normalize(companyName);
            }
        }
        return null;
    }

    /**
     * 企业名里是否包含某个已知城市（用于「武汉某某有限公司」这种）
     */
    private boolean containsKnownCity(String companyName) {
        if (companyName == null) {
            return false;
        }
        for (String city : KNOWN_CITIES) {
            if (companyName.contains(city)) {
                return true;
            }
        }
        return false;
    }

    /** 常见城市名（按长度降序，避免「上海」被「上」之类误匹配） */
    private static final List<String> KNOWN_CITIES = List.of(
            "乌鲁木齐", "呼和浩特", "哈尔滨", "石家庄", "秦皇岛", "张家口", "包头",
            "北京", "上海", "天津", "重庆", "广州", "深圳", "珠海", "东莞", "佛山", "中山", "惠州", "汕头",
            "杭州", "宁波", "温州", "嘉兴", "绍兴", "金华", "义乌",
            "南京", "苏州", "无锡", "常州", "南通", "扬州", "徐州", "昆山",
            "武汉", "宜昌", "襄阳", "黄石", "十堰", "荆州", "孝感", "黄冈", "恩施",
            "成都", "绵阳", "西安", "长沙", "郑州", "合肥", "济南", "青岛", "烟台", "潍坊",
            "福州", "厦门", "泉州", "南昌", "太原", "沈阳", "大连", "长春",
            "南宁", "昆明", "贵阳", "兰州", "银川", "西宁", "拉萨", "海口", "三亚"
    );

    private Map<String, Object> brief(String type, String studentNo, String name, String companyName, Long id) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", type);
        m.put("id", id);
        m.put("studentNo", studentNo);
        m.put("name", name);
        m.put("companyName", companyName);
        return m;
    }

    private List<Map<String, Object>> toResult(Map<String, Integer> counter, int unknown) {
        List<Map<String, Object>> result = new ArrayList<>();
        counter.forEach((city, cnt) -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", city);
            item.put("value", cnt);
            result.add(item);
        });
        // 按人数降序
        result.sort((a, b) -> ((Integer) b.get("value")) - ((Integer) a.get("value")));
        if (unknown > 0) {
            Map<String, Object> other = new LinkedHashMap<>();
            other.put("name", "其他");
            other.put("value", unknown);
            result.add(other);
        }
        return result;
    }
}
