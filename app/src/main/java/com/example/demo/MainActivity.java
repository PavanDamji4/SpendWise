package com.example.demo;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.demo.adapter.ExpenseAdapter;
import com.example.demo.model.Expense;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private TextView weekTotalText, monthTotalText;
    private RecyclerView recyclerView;
    private ExpenseAdapter adapter;
    private List<Expense> expenseList;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("d/M/yyyy", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        if (mAuth.getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        weekTotalText = findViewById(R.id.weekTotalText);
        monthTotalText = findViewById(R.id.monthTotalText);
        recyclerView = findViewById(R.id.recentExpensesRecycler);
        FloatingActionButton fab = findViewById(R.id.addExpenseFab);
        ImageButton profileButton = findViewById(R.id.profileButton);

        expenseList = new ArrayList<>();
        adapter = new ExpenseAdapter(expenseList);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        fab.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, AddExpenseActivity.class));
        });

        profileButton.setOnClickListener(v -> showProfileDialog());

        loadExpenses();
    }

    private void showProfileDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_profile, null);
        TextView tvEmail = dialogView.findViewById(R.id.tvProfileEmail);
        Button btnLogout = dialogView.findViewById(R.id.btnLogout);

        if (mAuth.getCurrentUser() != null) {
            tvEmail.setText(mAuth.getCurrentUser().getEmail());
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(dialogView)
                .create();

        btnLogout.setOnClickListener(v -> {
            mAuth.signOut();
            dialog.dismiss();
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
            finish();
        });

        dialog.show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadExpenses();
    }

    private void loadExpenses() {
        String userId = mAuth.getUid();
        if (userId == null) return;

        db.collection("users").document(userId).collection("expenses")
                .orderBy("date", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    expenseList.clear();
                    double weekTotal = 0;
                    double monthTotal = 0;

                    Calendar now = Calendar.getInstance();
                    int currentWeek = now.get(Calendar.WEEK_OF_YEAR);
                    int currentMonth = now.get(Calendar.MONTH);
                    int currentYear = now.get(Calendar.YEAR);

                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        Expense expense = doc.toObject(Expense.class);
                        if (expense == null) continue;

                        try {
                            Date expenseDate = dateFormat.parse(expense.getDate());
                            Calendar expCal = Calendar.getInstance();
                            expCal.setTime(expenseDate);

                            int expWeek = expCal.get(Calendar.WEEK_OF_YEAR);
                            int expMonth = expCal.get(Calendar.MONTH);
                            int expYear = expCal.get(Calendar.YEAR);

                            if (expYear == currentYear) {
                                if (expMonth == currentMonth) {
                                    monthTotal += expense.getAmount();
                                }
                                if (expWeek == currentWeek) {
                                    weekTotal += expense.getAmount();
                                }
                            }
                        } catch (ParseException e) {
                            e.printStackTrace();
                        }

                        if (expenseList.size() < 10) {
                            expenseList.add(expense);
                        }
                    }
                    adapter.notifyDataSetChanged();
                    weekTotalText.setText("$" + String.format(Locale.getDefault(), "%.2f", weekTotal));
                    monthTotalText.setText("$" + String.format(Locale.getDefault(), "%.2f", monthTotal));
                });
    }
}