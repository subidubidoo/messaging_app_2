package com.example.ntl;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;

import java.util.Locale;

public class Signin extends Fragment {

    TextView t1, t2, toSignupTv, emailerror, passerror;
    EditText edemail, edpass;
    Button btsignin;
    String email, pass;

    public Signin() {
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_signin, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        t1 = view.findViewById(R.id.t1);
        t2 = view.findViewById(R.id.t_password);
        edemail = view.findViewById(R.id.emailtext);
        edpass = view.findViewById(R.id.passwordtext);
        btsignin = view.findViewById(R.id.signinbt);
        toSignupTv = view.findViewById(R.id.toSignupTv);
        emailerror = view.findViewById(R.id.erroremailtx);
        passerror = view.findViewById(R.id.errorpasstx);

        edemail.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                t1.setTypeface(null, Typeface.BOLD);
                t2.setTextColor(Color.parseColor("#899499"));
            } else {
                t1.setTypeface(null, Typeface.NORMAL);
                t2.setTextColor(Color.parseColor("#FDFDFD"));
            }
        });

        edpass.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                t2.setTypeface(null, Typeface.BOLD);
                t1.setTextColor(Color.parseColor("#899499"));
            } else {
                t2.setTypeface(null, Typeface.NORMAL);
                t1.setTextColor(Color.parseColor("#FDFDFD"));
            }
        });

        btsignin.setOnClickListener(v -> {
            pass = edpass.getText().toString().trim();
            email = edemail.getText().toString().trim().toLowerCase(Locale.ROOT);

            boolean emailBad = email.length() == 0 || !email.contains("@")
                    || email.length() < email.indexOf("@") + 5;
            boolean passBad = pass.length() < 8;

            emailerror.setVisibility(emailBad ? View.VISIBLE : View.INVISIBLE);
            passerror.setVisibility(passBad ? View.VISIBLE : View.INVISIBLE);
            if (emailBad || passBad) return;   // don't contact Firebase with invalid input

            btsignin.setEnabled(false);        // stops double taps while we wait

            FirebaseAuth.getInstance()
                    .signInWithEmailAndPassword(email, pass)
                    .addOnSuccessListener(result -> {
                        if (!isAdded()) return;
                        startActivity(new Intent(requireActivity(), Homepage.class));
                        requireActivity().finish();
                    })
                    .addOnFailureListener(e -> {
                        if (!isAdded()) return;
                        btsignin.setEnabled(true);
                        if (e instanceof FirebaseAuthInvalidUserException
                                || e instanceof FirebaseAuthInvalidCredentialsException) {
                            emailerror.setVisibility(View.VISIBLE);
                            passerror.setVisibility(View.VISIBLE);
                            Toast.makeText(requireContext(), "Wrong email or password",
                                    Toast.LENGTH_SHORT).show();
                        } else {
                            // e.g. no internet
                            Toast.makeText(requireContext(), e.getMessage(),
                                    Toast.LENGTH_LONG).show();
                        }
                    });
        });

        toSignupTv.setOnClickListener(v -> {
            requireActivity().getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragmentContainerView, new Signup())
                    .addToBackStack(null)
                    .commit();
        });
    }
}