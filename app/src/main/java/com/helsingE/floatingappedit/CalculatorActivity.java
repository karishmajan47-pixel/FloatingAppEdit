package com.helsingE.floatingappedit;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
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
        root.setPadding(30, 40, 30, 30);

        display = new TextView(this);
        display.setTextSize(40);
        display.setTextColor(Color.WHITE);
        display.setGravity(Gravity.END | Gravity.BOTTOM);
        display.setText("0");
        display.setPadding(0, 0, 20, 40);
        // Give the display a bit more height so it doesn't get squished
        root.addView(display, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.5f));

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(4);
        grid.setRowCount(5);

        String[] buttons = {
                "AC", "DEL", "%", "/",
                "7", "8", "9", "*",
                "4", "5", "6", "-",
                "1", "2", "3", "+",
                "0", ".", "=", "="
        };

        for (String text : buttons) {
            // USE TEXTVIEW INSTEAD OF BUTTON TO PREVENT INFINIX THEME BUGS
            TextView btn = new TextView(this);
            btn.setText(text);
            btn.setTextSize(26f);
            btn.setTextColor(Color.WHITE); // Force white text
            btn.setGravity(Gravity.CENTER);
            btn.setTypeface(Typeface.DEFAULT_BOLD);
            
            // Create rounded background
            GradientDrawable shape = new GradientDrawable();
            shape.setShape(GradientDrawable.RECTANGLE);
            shape.setCornerRadius(100); // Make it circular

            if (text.equals("=")) {
                shape.setColor(Color.parseColor("#FF9800")); // Orange
            } else if (text.matches("[0-9.]")) {
                shape.setColor(Color.parseColor("#333333")); // Dark Gray
            } else {
                shape.setColor(Color.parseColor("#555555")); // Light Gray for operators
            }
            btn.setBackground(shape);

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = 0;
            params.rowSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            params.setMargins(12, 12, 12, 12); // Add spacing between buttons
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
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 4f));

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
            // Remove the .0 if it's a whole number
            if (result == (long) result) {
                display.setText(String.format("%d", (long) result));
            } else {
                display.setText(String.valueOf(result));
            }
            currentInput = String.valueOf(result);
            operator = "";
        }
    }
}
