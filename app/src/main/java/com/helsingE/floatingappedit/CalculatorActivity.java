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
    private boolean isNewInput = true;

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

        // CHANGED THE FIRST BUTTON TO '%'
        String[] buttons = {
                "%", "C", "DEL", "/",
                "7", "8", "9", "*",
                "4", "5", "6", "-",
                "1", "2", "3", "+",
                "0", ".", "=", "=" 
        };

        for (int i = 0; i < buttons.length; i++) {
            String text = buttons[i];
            Button btn = new Button(this);
            btn.setText(text);
            btn.setTextSize(24);
            btn.setTextColor(Color.WHITE);

            if (text.equals("=")) {
                btn.setBackgroundColor(Color.parseColor("#4CAF50")); // Green
            } else if (text.matches("[+\\-*/%CD]") || text.equals("C") || text.equals("DEL")) {
                btn.setBackgroundColor(Color.parseColor("#555555")); // Dark Gray
            } else {
                btn.setBackgroundColor(Color.parseColor("#333333")); // Light Gray
            }

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = 0;

            if (i == 18) { // Make the '=' button span 2 columns
                params.rowSpec = GridLayout.spec(4, 1f);
                params.columnSpec = GridLayout.spec(2, 2, 1f); 
                grid.addView(btn, params);
                break; // Skip the extra "=" in the array
            } else {
                params.rowSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
                params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
                params.setMargins(8, 8, 8, 8);
                btn.setLayoutParams(params);
                grid.addView(btn);
            }

            final String btnText = text;
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    handleButton(btnText);
                }
            });
        }

        root.addView(grid, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 3f));

        setContentView(root);
    }

    private void handleButton(String text) {
        if (text.equals("C")) {
            currentInput = "";
            operator = "";
            firstOperand = 0;
            display.setText("0");
            isNewInput = true;
        } else if (text.equals("DEL")) {
            if (currentInput.length() > 0) {
                currentInput = currentInput.substring(0, currentInput.length() - 1);
                display.setText(currentInput.isEmpty() ? "0" : currentInput);
            }
        } else if (text.equals("=")) {
            calculateResult();
        } else if (text.equals("%")) {
            if (!currentInput.isEmpty()) {
                double val = Double.parseDouble(currentInput) / 100.0;
                currentInput = String.valueOf(val);
                display.setText(currentInput);
            }
        } else if (text.matches("[+\\-*/]")) {
            if (!currentInput.isEmpty()) {
                firstOperand = Double.parseDouble(currentInput);
                operator = text;
                isNewInput = true;
            }
        } else {
            if (isNewInput) {
                currentInput = text;
                isNewInput = false;
            } else {
                currentInput += text;
            }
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
            }
            
            // Clean up the result (remove .0 if it's a whole number)
            if (result == (long) result) {
                display.setText(String.format("%d", (long) result));
                currentInput = String.format("%d", (long) result);
            } else {
                display.setText(String.valueOf(result));
                currentInput = String.valueOf(result);
            }
            operator = "";
            isNewInput = true;
        }
    }
}
