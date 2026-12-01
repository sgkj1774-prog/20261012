package com.example.healthrecorder;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import androidx.appcompat.app.AppCompatActivity;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class ChartActivity extends AppCompatActivity {
    private LineChart chartWeight, chartBP;
    private List<Record> allRecords;
    /** 当前图表引用的数据列表（Entry 的 x 值 = 此列表下标），供点击气泡取详情 */
    private final List<Record> chartRecords = new ArrayList<>();
    private HealthRepository repository;
    private Spinner spinnerRange;
    private Spinner spinnerChartUser;
    private List<User> userList;
    private List<Integer> userIds;
    private int selectedUserId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chart);

        chartWeight = findViewById(R.id.chartWeight);
        chartBP = findViewById(R.id.chartBP);
        spinnerRange = findViewById(R.id.spinnerRange);
        spinnerChartUser = findViewById(R.id.spinnerChartUser);

        repository = HealthRepository.getInstance(getApplicationContext());

        // Check if MainActivity passed a user_id
        selectedUserId = getIntent().getIntExtra("user_id", -1);

        setupChartUserSpinner();

        setupChart(chartWeight, "体重趋势 (kg)", Color.rgb(76, 175, 80));
        setupChart(chartBP, "血压变化 (mmHg)", Color.rgb(244, 67, 54));

        // 点击数据点弹出气泡：时间 + 数值
        ValueMarkerView marker = new ValueMarkerView(this, chartRecords);
        chartWeight.setMarker(marker);
        chartBP.setMarker(marker);

        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.chart_range_array, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRange.setAdapter(adapter);

        spinnerRange.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String[] ranges = {"all", "week", "month", "3month"};
                loadChartData(ranges[position]);
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        loadChartData("all");
    }

    private void setupChartUserSpinner() {
        userList = repository.getAllUsers();
        List<String> names = new ArrayList<>();
        userIds = new ArrayList<>();
        names.add("全部成员");
        userIds.add(-1);
        for (User u : userList) {
            names.add(u.getName());
            userIds.add(u.getId());
        }
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, names);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerChartUser.setAdapter(spinnerAdapter);

        // Set selection if a user was pre-selected
        if (selectedUserId > 0) {
            for (int i = 0; i < userIds.size(); i++) {
                if (userIds.get(i) == selectedUserId) {
                    spinnerChartUser.setSelection(i);
                    break;
                }
            }
        }

        spinnerChartUser.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedUserId = userIds.get(position);
                loadChartData("all");
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void setupChart(LineChart chart, String title, int color) {
        chart.getDescription().setText(title);
        chart.getDescription().setTextSize(14f);
        chart.setDrawGridBackground(false);
        chart.setTouchEnabled(true);
        chart.setDragEnabled(true);
        chart.setScaleEnabled(true);
        chart.setPinchZoom(true);
        chart.setDoubleTapToZoomEnabled(true);
        chart.setMaxVisibleValueCount(100);

        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setLabelRotationAngle(-45f);
        xAxis.setValueFormatter(new ValueFormatter() {
            private final SimpleDateFormat sdf = new SimpleDateFormat("MM/dd", Locale.getDefault());
            @Override
            public String getFormattedValue(float value) {
                int idx = (int) value;
                if (idx >= 0 && idx < allRecords.size()) {
                    return sdf.format(allRecords.get(idx).getDate());
                }
                return "";
            }
        });

        chart.getAxisLeft().setDrawGridLines(true);
        chart.getAxisRight().setEnabled(false);
        chart.getLegend().setEnabled(true);
        chart.setAutoScaleMinMaxEnabled(true);
    }

    private void loadChartData(String range) {
        long now = System.currentTimeMillis();
        long cutoff = 0;
        if ("week".equals(range)) cutoff = now - 7L * 24 * 3600 * 1000;
        else if ("month".equals(range)) cutoff = now - 30L * 24 * 3600 * 1000;
        else if ("3month".equals(range)) cutoff = now - 90L * 24 * 3600 * 1000;

        allRecords = repository.getRecordsForChartByUserId(selectedUserId);

        List<Record> filtered = new ArrayList<>();
        for (Record r : allRecords) {
            if (cutoff == 0 || r.getDate().getTime() >= cutoff) filtered.add(r);
        }
        chartRecords.clear();
        chartRecords.addAll(filtered);

        // Weight chart - 优化大数据量显示
        ArrayList<Entry> weightEntries = new ArrayList<>();
        boolean hasWeight = false;
        for (int i = 0; i < filtered.size(); i++) {
            float w = filtered.get(i).getWeight();
            if (w > 0) {
                weightEntries.add(new Entry(i, w));
                hasWeight = true;
            }
        }
        if (hasWeight) {
            LineDataSet weightSet = new LineDataSet(weightEntries, "体重 (kg)");
            weightSet.setColor(Color.rgb(76, 175, 80));
            weightSet.setCircleColor(Color.rgb(76, 175, 80));
            weightSet.setLineWidth(2f);
            weightSet.setCircleRadius(filtered.size() > 50 ? 2f : 4f);
            weightSet.setValueTextSize(0f);  // 大数据量隐藏数值标注
            weightSet.setDrawFilled(true);
            weightSet.setFillColor(Color.rgb(200, 230, 201));
            weightSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);  // 平滑曲线

            LineData lineData = new LineData(weightSet);

            // === 醒目标注最高/最低值（范围覆盖超过 90 天时只取最近 3 个月部分）===
            long cutoff90 = now - 90L * 24 * 3600 * 1000;
            Entry maxE = findExtreme(weightEntries, cutoff90, true);
            Entry minE = findExtreme(weightEntries, cutoff90, false);
            if (maxE != null) {
                lineData.addDataSet(extremeSet(maxE, "最高", Color.rgb(244, 67, 54), true));
            }
            if (minE != null && minE != maxE) {
                lineData.addDataSet(extremeSet(minE, "最低", Color.rgb(33, 150, 243), true));
            }

            chartWeight.setData(lineData);
            chartWeight.getDescription().setText("体重趋势 (kg)");
            chartWeight.setVisibleXRangeMinimum(10f);
            chartWeight.moveViewToX(weightEntries.size() - 1);
        } else {
            chartWeight.clear();
            chartWeight.getDescription().setText("暂无体重数据");
        }

        // BP chart
        ArrayList<Entry> sysEntries = new ArrayList<>();
        ArrayList<Entry> diaEntries = new ArrayList<>();
        boolean hasBP = false;
        for (int i = 0; i < filtered.size(); i++) {
            int sys = filtered.get(i).getSystolic();
            int dia = filtered.get(i).getDiastolic();
            if (sys > 0 && dia > 0) {
                sysEntries.add(new Entry(i, sys));
                diaEntries.add(new Entry(i, dia));
                hasBP = true;
            }
        }
        if (hasBP) {
            LineDataSet sysSet = new LineDataSet(sysEntries, "收缩压");
            sysSet.setColor(Color.rgb(244, 67, 54));
            sysSet.setCircleColor(Color.rgb(244, 67, 54));
            sysSet.setLineWidth(2f);
            sysSet.setCircleRadius(filtered.size() > 50 ? 2f : 4f);
            sysSet.setValueTextSize(0f);
            LineDataSet diaSet = new LineDataSet(diaEntries, "舒张压");
            diaSet.setColor(Color.rgb(33, 150, 243));
            diaSet.setCircleColor(Color.rgb(33, 150, 243));
            diaSet.setLineWidth(2f);
            diaSet.setCircleRadius(filtered.size() > 50 ? 2f : 4f);
            diaSet.setValueTextSize(0f);

            // === 与体重趋势一致：收缩压/舒张压分别标注最近 90 天的最高与最低 ===
            LineData bpData = new LineData(sysSet, diaSet);
            long cutoff90 = now - 90L * 24 * 3600 * 1000;
            Entry sysMax = findExtreme(sysEntries, cutoff90, true);
            Entry sysMin = findExtreme(sysEntries, cutoff90, false);
            Entry diaMax = findExtreme(diaEntries, cutoff90, true);
            Entry diaMin = findExtreme(diaEntries, cutoff90, false);
            if (sysMax != null) {
                bpData.addDataSet(extremeSet(sysMax, "收缩压最高", Color.rgb(244, 67, 54), false));
            }
            if (sysMin != null && sysMin != sysMax) {
                bpData.addDataSet(extremeSet(sysMin, "收缩压最低", Color.rgb(33, 150, 243), false));
            }
            if (diaMax != null) {
                bpData.addDataSet(extremeSet(diaMax, "舒张压最高", Color.rgb(244, 67, 54), false));
            }
            if (diaMin != null && diaMin != diaMax) {
                bpData.addDataSet(extremeSet(diaMin, "舒张压最低", Color.rgb(33, 150, 243), false));
            }

            chartBP.setData(bpData);
            chartBP.getDescription().setText("血压变化 (mmHg)");
            chartBP.setVisibleXRangeMinimum(10f);
            chartBP.moveViewToX(sysEntries.size() - 1);
        } else {
            chartBP.clear();
            chartBP.getDescription().setText("暂无血压数据");
        }

        chartWeight.invalidate();
        chartBP.invalidate();
    }

    /**
     * 找最近 90 天内某条曲线的最高/最低点；若窗口内没有数据则退化为整图极值。
     * Entry 的 x 即 chartRecords 下标，日期可由此还原。
     */
    private Entry findExtreme(List<Entry> entries, long cutoff90, boolean max) {
        Entry best = null;
        for (Entry e : entries) {
            Record r = chartRecords.get((int) e.getX());
            if (r.getDate().getTime() < cutoff90) continue;
            if (best == null || (max ? e.getY() > best.getY() : e.getY() < best.getY())) best = e;
        }
        if (best == null) {
            for (Entry e : entries) {
                if (best == null || (max ? e.getY() > best.getY() : e.getY() < best.getY())) best = e;
            }
        }
        return best;
    }

    /** 构造极值标注数据集：只画一个大圆点并带文字（如「最高 72.5」） */
    private LineDataSet extremeSet(Entry e, String label, int color, boolean decimal) {
        LineDataSet set = new LineDataSet(
                new ArrayList<>(Collections.singletonList(e)), label);
        set.setColor(color);
        set.setCircleColor(color);
        set.setCircleHoleColor(Color.WHITE);
        set.setCircleRadius(8f);
        set.setLineWidth(0f);
        set.setDrawValues(true);
        set.setValueTextSize(12f);
        set.setValueTextColor(color);
        set.setValueFormatter(new ValueFormatter() {
            @Override
            public String getPointLabel(Entry entry) {
                String value = decimal
                        ? String.format(Locale.US, "%.1f", entry.getY())
                        : String.format(Locale.US, "%d", Math.round(entry.getY()));
                return label + " " + value;
            }
        });
        return set;
    }
}
