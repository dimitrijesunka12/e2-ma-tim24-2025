package rs.ac.uns.ftn.mobileapp.activities;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.fragments.OneTimeTasksFragment;
import rs.ac.uns.ftn.mobileapp.fragments.RepeatingTasksFragment;

public class TaskListActivity extends AppCompatActivity {

    private TabLayout tabLayout;
    private ViewPager2 viewPager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_task_list);

        tabLayout = findViewById(R.id.tab_layout);
        viewPager = findViewById(R.id.view_pager);

        // Set up ViewPager with adapter
        TaskListPagerAdapter adapter = new TaskListPagerAdapter(this);
        viewPager.setAdapter(adapter);

        // Connect TabLayout with ViewPager2
        new TabLayoutMediator(tabLayout, viewPager,
                (tab, position) -> {
                    switch (position) {
                        case 0:
                            tab.setText("One-Time Tasks");
                            break;
                        case 1:
                            tab.setText("Repeating Tasks");
                            break;
                    }
                }
        ).attach();
    }

    // ViewPager2 Adapter
    private static class TaskListPagerAdapter extends FragmentStateAdapter {

        public TaskListPagerAdapter(@NonNull FragmentActivity fragmentActivity) {
            super(fragmentActivity);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            switch (position) {
                case 0:
                    return new OneTimeTasksFragment();
                case 1:
                    return new RepeatingTasksFragment();
                default:
                    return new OneTimeTasksFragment();
            }
        }

        @Override
        public int getItemCount() {
            return 2; // Two tabs
        }
    }
}
