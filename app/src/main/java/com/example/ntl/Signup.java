package com.example.ntl;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.TextViewKt;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class Signup extends Fragment {

    EditText usernametext, emailtext, phonetext, dobtext, passwordtext, passwordtext2;
    Button signupbt , backbt;
    Integer s,c,sm;
    String insset;
    String username,email,phone,dob,pass,confirmPass;
    TextView temail , tpass1,tpass2,tdate,tname,tphone, accExistsTv,ins;
    TextView error1,error2,error3,error4,error5 , error6;
    String sympol = "!@#$%^&*()-_=+[]{}|;:',.<>?/~`";
    String Captal = "ABCDEFGHIJKLMNOPQRSTUWVXYZ";
    String small = "qwertyuiopasdfghjklzxcvbnm";

    public Signup() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_signup, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);


        usernametext = view.findViewById(R.id.usernametext);
        emailtext = view.findViewById(R.id.emailtext);
        phonetext = view.findViewById(R.id.phonetext);
        dobtext = view.findViewById(R.id.dobtext);
        passwordtext = view.findViewById(R.id.passwordtext);
        passwordtext2 = view.findViewById(R.id.passwordtext2);
        signupbt = view.findViewById(R.id.signupbt);

        temail = view.findViewById(R.id.t_email);
        tpass1 = view.findViewById(R.id.t_password);
        tpass2= view.findViewById(R.id.t_password2);
        tdate = view.findViewById(R.id.t_dob);
        tname= view.findViewById(R.id.t_username);
        tphone   = view.findViewById(R.id.t_phone);
        accExistsTv = view.findViewById(R.id.accountExists);
        ins = view.findViewById(R.id.passwordInstructions);

        dobtext.setOnClickListener(v -> {
            final Calendar calendar = Calendar.getInstance();
            int year = calendar.get(Calendar.YEAR);
            int month = calendar.get(Calendar.MONTH);
            int day = calendar.get(Calendar.DAY_OF_MONTH);

            DatePickerDialog datePickerDialog = new DatePickerDialog(
                    requireContext(),
                    (view1, year1, month1, dayOfMonth) -> {
                        String selectedDate = year1 + "-" + (month1 + 1) + "-" + dayOfMonth;
                        dobtext.setText(selectedDate);
                    },
                    year, month, day
            );
            datePickerDialog.show();

        });
        usernametext.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                tname.setTypeface(null, Typeface.BOLD);
                temail.setTextColor(Color.parseColor("#899499"));
                tpass1.setTextColor(Color.parseColor("#899499"));
                tpass2.setTextColor(Color.parseColor("#899499"));
                tdate.setTextColor(Color.parseColor("#899499"));
                tphone.setTextColor(Color.parseColor("#899499"));
            } else {
                tname.setTypeface(null, Typeface.NORMAL);
                temail.setTextColor(Color.parseColor("#FDFDFD"));
                tpass1.setTextColor(Color.parseColor("#FDFDFD"));
                tpass2.setTextColor(Color.parseColor("#FDFDFD"));
                tdate.setTextColor(Color.parseColor("#FDFDFD"));
                tphone.setTextColor(Color.parseColor("#FDFDFD"));
            }
        });
        emailtext.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                temail.setTypeface(null, Typeface.BOLD);
                tname.setTextColor(Color.parseColor("#899499"));
                tpass1.setTextColor(Color.parseColor("#899499"));
                tpass2.setTextColor(Color.parseColor("#899499"));
                tdate.setTextColor(Color.parseColor("#899499"));
                tphone.setTextColor(Color.parseColor("#899499"));
            } else {
                temail.setTypeface(null, Typeface.NORMAL);
                tname.setTextColor(Color.parseColor("#FDFDFD"));
                tpass1.setTextColor(Color.parseColor("#FDFDFD"));
                tpass2.setTextColor(Color.parseColor("#FDFDFD"));
                tdate.setTextColor(Color.parseColor("#FDFDFD"));
                tphone.setTextColor(Color.parseColor("#FDFDFD"));
            }
        });
        phonetext.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                tphone.setTypeface(null, Typeface.BOLD);
                temail.setTextColor(Color.parseColor("#899499"));
                tpass1.setTextColor(Color.parseColor("#899499"));
                tpass2.setTextColor(Color.parseColor("#899499"));
                tdate.setTextColor(Color.parseColor("#899499"));
                tname.setTextColor(Color.parseColor("#899499"));
            } else {
                tphone.setTypeface(null, Typeface.NORMAL);
                temail.setTextColor(Color.parseColor("#FDFDFD"));
                tpass1.setTextColor(Color.parseColor("#FDFDFD"));
                tpass2.setTextColor(Color.parseColor("#FDFDFD"));
                tdate.setTextColor(Color.parseColor("#FDFDFD"));
                tname.setTextColor(Color.parseColor("#FDFDFD"));
            }
        });

        passwordtext.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                tpass1.setTypeface(null, Typeface.BOLD);
                temail.setTextColor(Color.parseColor("#899499"));
                tname.setTextColor(Color.parseColor("#899499"));
                tpass2.setTextColor(Color.parseColor("#899499"));
                tdate.setTextColor(Color.parseColor("#899499"));
                tphone.setTextColor(Color.parseColor("#899499"));

                ins.setVisibility(View.VISIBLE);
            } else {
                tpass1.setTypeface(null, Typeface.NORMAL);
                temail.setTextColor(Color.parseColor("#FDFDFD"));
                tname.setTextColor(Color.parseColor("#FDFDFD"));
                tpass2.setTextColor(Color.parseColor("#FDFDFD"));
                tdate.setTextColor(Color.parseColor("#FDFDFD"));
                tphone.setTextColor(Color.parseColor("#FDFDFD"));
                ins.setVisibility(View.INVISIBLE);
            }
        });

        passwordtext.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence charSequence, int start, int before, int count) {
                String currentPass = charSequence.toString();

                s = 0;
                c = 0;
                sm = 0;
                for (int i = 0; i < currentPass.length(); i++) {
                    char ch = currentPass.charAt(i);
                    if (sympol.indexOf(ch) != -1) s++;
                    if (Captal.indexOf(ch) != -1) c++;
                    if (small.indexOf(ch) != -1) sm++;
                }

                insset = "";
                if (s == 0 || sm == 0 || c == 0 || currentPass.length() < 8) {
                    ins.setText("");
                }
                if (currentPass.length() < 8) {
                    insset = "• At least 8 characters\n";
                    ins.setText(insset);
                }
                if (c == 0) {

                        insset += "• At least one uppercase letter (A–Z)\n";
                        ins.setText(insset);

                }
                if (sm == 0) {
                    insset += "• At least one lowercase letter (a–z)\n";
                    ins.setText(insset);
                }
                if (s == 0) {
                    insset += "• At least one special character (!@#$%^*)";
                    ins.setText(insset);
                }
                boolean isValid = currentPass.length() >= 8 && s > 0 && c > 0 && sm > 0;
                ins.setVisibility(isValid ? View.INVISIBLE : View.VISIBLE);
            }

            @Override
            public void afterTextChanged(Editable editable) {
            }
        });
        passwordtext2.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                tpass2.setTypeface(null, Typeface.BOLD);
                temail.setTextColor(Color.parseColor("#899499"));
                tpass1.setTextColor(Color.parseColor("#899499"));
                tname.setTextColor(Color.parseColor("#899499"));
                tdate.setTextColor(Color.parseColor("#899499"));
                tphone.setTextColor(Color.parseColor("#899499"));

            } else {
                tpass2.setTypeface(null, Typeface.NORMAL);
                temail.setTextColor(Color.parseColor("#FDFDFD"));
                tpass1.setTextColor(Color.parseColor("#FDFDFD"));
                tname.setTextColor(Color.parseColor("#FDFDFD"));
                tdate.setTextColor(Color.parseColor("#FDFDFD"));
                tphone.setTextColor(Color.parseColor("#FDFDFD"));
            }
        });


        backbt = view.findViewById(R.id.backbt);
        error1 = view.findViewById(R.id.errortx1);
        error2 = view.findViewById(R.id.errortx2);
        error3 = view.findViewById(R.id.errortx3);
        error4 = view.findViewById(R.id.errortx4);
        error5 = view.findViewById(R.id.errortx5);
        error6 = view.findViewById(R.id.errortx6);

        signupbt.setOnClickListener(v -> {
            tpass2.setTypeface(null, Typeface.NORMAL);
            tphone.setTypeface(null, Typeface.NORMAL);
            tdate.setTypeface(null, Typeface.NORMAL);
            tname.setTypeface(null, Typeface.NORMAL);
            temail.setTypeface(null, Typeface.NORMAL);
            tpass1.setTypeface(null, Typeface.NORMAL);
            temail.setTextColor(Color.parseColor("#FDFDFD"));
            tpass1.setTextColor(Color.parseColor("#FDFDFD"));
            tname.setTextColor(Color.parseColor("#FDFDFD"));
            tdate.setTextColor(Color.parseColor("#FDFDFD"));
            tphone.setTextColor(Color.parseColor("#FDFDFD"));
            tpass2.setTextColor(Color.parseColor("#FDFDFD"));

            username = usernametext.getText().toString().trim();
            email = emailtext.getText().toString().trim();
            phone = phonetext.getText().toString().trim();
            dob = dobtext.getText().toString().trim();
            pass = passwordtext.getText().toString().trim();
            confirmPass = passwordtext2.getText().toString().trim();




            if(username.length() == 0 || c==0 || s ==0 || sm ==0|| email.length()==0 || !email.contains("@" )|| email.length() <= email.indexOf("@")+5 || phone.length() !=10  ||  dob.length()==0 ||pass.length()<8 ||confirmPass.length() <8 ||  !confirmPass.equals(pass))
            {
                if (username.length() == 0)
                {
                    error1.setVisibility(view.VISIBLE);
                }
                else
                {
                    error1.setVisibility(view.INVISIBLE);
                }


                if (email.length()==0 || !email.contains("@" )|| email.length() <= email.indexOf("@")+5)
                {
                    error2.setVisibility(view.VISIBLE);
                }
                else
                {
                    error2.setVisibility(view.INVISIBLE);
                }


                if (phone.length() !=10 )
                {
                    error3.setVisibility(view.VISIBLE);
                }
                else
                {
                    error3.setVisibility(view.INVISIBLE);
                }


                if ( dob.length()==0)
                {
                    error4.setVisibility(view.VISIBLE);
                }
                else
                {
                    error4.setVisibility(view.INVISIBLE);
                }


                if (pass.length()<8|| c==0 || s ==0 || sm ==0 )
                {
                    error5.setVisibility(view.VISIBLE);
                }
                else
                {
                    error5.setVisibility(view.INVISIBLE);
                }


                if (confirmPass.length() <=8 ||  !confirmPass.equals(pass) )
                {
                    error6.setVisibility(view.VISIBLE);
                }
                else
                {
                    error6.setVisibility(view.INVISIBLE);
                }

            }



            else
            {
                signupbt.setEnabled(false);   // stops double taps while we wait
                final String emailLower = email.toLowerCase(Locale.ROOT);

                FirebaseAuth.getInstance()
                        .createUserWithEmailAndPassword(emailLower, pass)
                        .addOnSuccessListener(result -> {
                            String uid = result.getUser().getUid();

                            // this is what other people find you by (see "users" in Firestore)
                            Map<String, Object> profile = new HashMap<>();
                            profile.put("userName", username);
                            profile.put("email", emailLower);
                            profile.put("phoneNumber", phone);
                            profile.put("dob", dob);

                            FirebaseFirestore.getInstance()
                                    .collection("users").document(uid)
                                    .set(profile)
                                    .addOnCompleteListener(task -> {
                                        if (!task.isSuccessful()) {
                                            Log.e("SignUp", "Profile save failed", task.getException());
                                        }
                                        if (!isAdded()) return;
                                        // the new account stays signed in: go straight to the app
                                        startActivity(new Intent(requireActivity(), Homepage.class));
                                        requireActivity().finish();
                                    });
                        })
                        .addOnFailureListener(e -> {
                            Log.e("SignUp", "auth failed", e);
                            if (!isAdded()) return;
                            signupbt.setEnabled(true);
                            if (e instanceof FirebaseAuthUserCollisionException) {
                                accExistsTv.setVisibility(View.VISIBLE);
                            } else {
                                Toast.makeText(requireContext(), e.getMessage(), Toast.LENGTH_LONG).show();
                            }
                        });
            }
        });
        backbt.setOnClickListener(k -> {
            requireActivity().getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragmentContainerView, new Signin())
                    .addToBackStack(null)
                    .commit();
        });

    }
    private void goBackToSignIn() {
        androidx.fragment.app.FragmentManager fm = requireActivity().getSupportFragmentManager();
        if (fm.getBackStackEntryCount() > 0) {
            fm.popBackStack();
        } else {
            // Signup wasn't added to the back stack, so there's nothing to pop
            fm.beginTransaction()
                    .replace(R.id.fragmentContainerView, new Signin())
                    .commit();
        }
    }
}