package com.helsingE.floatingappedit;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

public class CalculatorActivity extends Activity {
    private TextView display;
    private String currentInput = "";
    private String operator = "";
    private double firstOperand = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#1E1E1E"));
        root.setPadding(20, 40, 20, 20);

        display = new TextView(this);
        display.setTextSize(40);
        display.setTextColor(Color.WHITE);
        display.setGravity(Gravity.END);
        display.setText("0");
        root.addView(display, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(4);
        grid.setRowCount(5);

        String[] buttons = {
                "AC", "DEL", "%", "/",
                "7", "8", "9", "*",
                "4", "5", "6", "-",
                "1", "2", "3", "+",
                "0", ".", "=", "=" // '=' spans 2 rows in real calc, but this works fine
        };

        for (String text : buttons) {
            Button btn = new Button(this);
            btn.setText(text);
            btn.setTextSize(24);
            btn.setTextColor(Color.WHITE);
            
            // Colors to match your screenshot
            if (text.equals("=")) {
                btn.setBackgroundColor(Color.parseColor("#FF9800")); // Orange
            } else if (text.matches("[0-9.]")) {
                btn.setBackgroundColor(Color.parseColor("#333333")); // Dark Gray
            } else {
                btn.setBackgroundColor(Color.parseColor("#555555")); // Light Gray for operators
            }

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = 0;
            params.rowSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            params.setMargins(8, 8, 8, 8);
            btn.setLayoutParams(params);

            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    handleButton(text);
                }
            });
            grid.addView(btn);
        }

        root.addView(grid, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 3f));

        setContentView(root);
    }

    private void handleButton(String text) {
        if (text.equals("AC")) {
            currentInput = "";
            operator = "";
            firstOperand = 0;
            display.setText("0");
        } else if (text.equals("DEL")) {
            if (currentInput.length() > 0) {
                currentInput = currentInput.substring(0, currentInput.length() - 1);
                display.setText(currentInput.isEmpty() ? "0" : currentInput);
            }
        } else if (text.equals("=")) {
            calculateResult();
        } else if (text.matches("[+\\-*/%]")) {
            if (!currentInput.isEmpty()) {
                firstOperand = Double.parseDouble(currentInput);
                operator = text;
                currentInput = "";
            }
        } else {
            currentInput += text;
            display.setText(currentInput);
        }
    }

    private void calculateResult() {
        if (!currentInput.isEmpty() && !operator.isEmpty()) {
            double secondOperand = Double.parseDouble(currentInput);
            double result = 0;
            switch (operator) {
                case "+": result = firstOperand + secondOperand; break;
                case "-": result = firstOperand - secondOperand; break;
                case "*": result = firstOperand * secondOperand; break;
                case "/": 
                    if (secondOperand != 0) result = firstOperand / secondOperand; 
                    else result = 0;
                    break;
                case "%": result = firstOperand % secondOperand; break;
            }
            display.setText(String.valueOf(result));
            currentInput = String.valueOf(result);
            operator = "";
        }
    }
}
