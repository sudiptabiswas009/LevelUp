package frontend.screens;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModelProvider;
import com.example.levelup.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import frontend.viewmodels.VocabularyViewModel;
import frontend.viewmodels.VocabularyViewModel.Entry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntConsumer;

public final class VocabularyFragment extends LevelFragment {
    private VocabularyViewModel model;
    private final List<String> sets=new ArrayList<>(), topics=new ArrayList<>();
    private List<String> statuses;
    private List<Entry> results=List.of();
    private final Words adapter=new Words();
    private EditText search;
    private ListView list;
    private int set,topic,status;
    private long seed=ThreadLocalRandom.current().nextLong();
    private AlertDialog dialog;
    private List<Entry> deck;
    private int index;
    private boolean practicing,revealed;

    public VocabularyFragment() { super(R.layout.lu_vocabulary); }

    @Override void bind() {
        click(R.id.wordsBack,() -> show(0));
    }

    @Override public void onViewCreated(View view,Bundle state) {
        super.onViewCreated(view,state);
        model=new ViewModelProvider(this).get(VocabularyViewModel.class);
        list=v(R.id.wordList);
        list.setAdapter(adapter);
        search=v(R.id.wordSearch);
        statuses=List.of(getString(R.string.word_all),getString(R.string.word_new),getString(R.string.word_learned));
        if(state!=null) {
            seed=state.getLong("shuffleSeed",seed);
            set=state.getInt("set");
            topic=state.getInt("topic");
            status=state.getInt("status");
            search.setText(state.getString("query"));
            search.setSelection(search.length());
        }
        model.library().observe(getViewLifecycleOwner(),words -> {
            if(words.isEmpty()) {
                text(R.id.wordCount,getString(R.string.word_error));
                return;
            }
            sets.clear();
            topics.clear();
            sets.add(getString(R.string.word_all_sets));
            topics.add(getString(R.string.word_all_topics));
            for(Entry entry:words) {
                if(entry.set==sets.size()) sets.add(getString(R.string.word_title,entry.set));
                if(!topics.contains(entry.category)) topics.add(entry.category);
            }
            click(R.id.wordSet,() -> choose(sets,set,i -> set=i));
            click(R.id.wordTopic,() -> choose(topics,topic,i -> topic=i));
            click(R.id.wordStatus,() -> choose(statuses,status,i -> status=i));
            click(R.id.clearWords,() -> {
                set=topic=status=0;
                search.setText("");
                hideKeyboard();
            });
            click(R.id.shuffleWords,() -> {
                hideKeyboard();
                if(results.size()<2) return;
                Entry first=results.get(0);
                do {
                    seed=ThreadLocalRandom.current().nextLong();
                } while(filtered().get(0)==first);
                refreshList(true);
            });
            list.setOnItemClickListener((parent,row,i,id) -> {
                Entry selected=results.get(i);
                model.recordRead(selected);
                open(List.of(selected),false,0,true);
            });
            click(R.id.practiceWords,() -> {
                List<Entry> shuffled=new ArrayList<>(results);
                Collections.shuffle(shuffled);
                open(shuffled,true,0,false);
            });
            search.setOnEditorActionListener((v,id,event) -> {hideKeyboard();return true;});
            search.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
                public void onTextChanged(CharSequence s,int start,int before,int count) {}
                public void afterTextChanged(Editable s) { refreshList(true); }
            });
            refreshList(true);
            if(state!=null) {
                list.setSelectionFromTop(state.getInt("row"),state.getInt("top"));
                int[] order=state.getIntArray("deck");
                if(order!=null) {
                    List<Entry> restored=new ArrayList<>();
                    for(int i:order) restored.add(words.get(i));
                    // Add the dialog after the recreated activity has attached its window.
                    view.post(() -> {
                        if(getView()==view && view.isAttachedToWindow()) {
                            open(restored,state.getBoolean("practice"),state.getInt("index"),state.getBoolean("shown"));
                        }
                    });
                }
            }
        });
    }

    @Override public void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putLong("shuffleSeed",seed);
        state.putInt("set",set);
        state.putInt("topic",topic);
        state.putInt("status",status);
        state.putString("query",search.getText().toString());
        state.putInt("row",list.getFirstVisiblePosition());
        if(list.getChildCount()>0) state.putInt("top",list.getChildAt(0).getTop());
        if(deck!=null) {
            List<Entry> words=model.library().getValue();
            state.putIntArray("deck",deck.stream().mapToInt(words::indexOf).toArray());
            state.putInt("index",index);
            state.putBoolean("practice",practicing);
            state.putBoolean("shown",revealed);
        }
    }

    private void hideKeyboard() {
        requireContext().getSystemService(InputMethodManager.class)
                .hideSoftInputFromWindow(search.getWindowToken(),0);
        search.clearFocus();
    }

    private void choose(List<String> choices,int selected,IntConsumer change) {
        hideKeyboard();
        dialog=new MaterialAlertDialogBuilder(requireContext()).setTitle(choices.get(0))
                .setSingleChoiceItems(choices.toArray(new String[0]),selected,(d,i) -> {
                    change.accept(i);
                    refreshList(true);
                    d.dismiss();
                }).setNegativeButton(R.string.word_close,null).show();
    }

    private List<Entry> filtered() {
        return model.filter(search.getText().toString(),set,topic==0 ? "" : topics.get(topic),status,seed);
    }

    private void refreshList(boolean reset) {
        results=filtered();
        v(R.id.shuffleWords).setEnabled(results.size()>1);
        text(R.id.wordSet,getString(R.string.word_filter,sets.get(set)));
        text(R.id.wordTopic,getString(R.string.word_filter,topics.get(topic)));
        text(R.id.wordStatus,getString(R.string.word_filter,statuses.get(status)));
        List<Entry> all=model.library().getValue();
        text(R.id.learnedTotal,getString(R.string.word_progress,all.stream().filter(model::known).count(),all.size()));
        text(R.id.wordCount,results.isEmpty() ? getString(R.string.word_none) :
                getResources().getQuantityString(R.plurals.word_count,results.size(),results.size()));
        v(R.id.practiceWords).setEnabled(!results.isEmpty());
        visible(R.id.clearWords,results.isEmpty());
        adapter.notifyDataSetChanged();
        if(reset) list.setSelection(0);
    }

    private String readLabel(Entry entry) {
        int reads=model.reads(entry);
        return reads==0 ? getString(R.string.word_unread) :
                getResources().getQuantityString(R.plurals.word_reads,reads,reads);
    }

    private String group(Entry entry) { return getString(R.string.word_meta,entry.set,entry.category); }

    private final class Words extends BaseAdapter {
        public int getCount() {return results.size();}
        public Entry getItem(int position) {return results.get(position);}
        public long getItemId(int position) {return position;}
        public View getView(int position,View row,ViewGroup parent) {
            if(row==null) row=getLayoutInflater().inflate(R.layout.word_row,parent,false);
            Entry entry=getItem(position);
            TextView label=row.findViewById(R.id.wordGroup);
            boolean done=model.known(entry);
            label.setTextColor(requireContext().getColor(done ? R.color.lu_green : R.color.lu_purple));
            label.setText(done ? getString(R.string.word_status,group(entry),getString(R.string.word_learned)) : group(entry));
            row.<TextView>findViewById(R.id.wordHead).setText(entry.word);
            row.<TextView>findViewById(R.id.wordDefinition).setText(entry.meaning);
            TextView reads=row.findViewById(R.id.wordReads);
            reads.setText(readLabel(entry));
            reads.setTextColor(requireContext().getColor(model.reads(entry)>0 ? R.color.lu_purple : R.color.lu_muted));
            return row;
        }
    }

    private void open(List<Entry> entries,boolean practice,int start,boolean shown) {
        hideKeyboard();
        // Freeze the selection so learning a word cannot skip the next card in a filtered deck.
        deck=entries;
        index=start;
        practicing=practice;
        revealed=shown;
        ScrollView card=(ScrollView)getLayoutInflater().inflate(R.layout.word_card,null,false);
        MaterialAlertDialogBuilder builder=new MaterialAlertDialogBuilder(requireContext())
                .setView(card).setPositiveButton(R.string.word_done,null);
        if(practice) builder.setNegativeButton(R.string.word_close,null);
        dialog=builder.show();
        dialog.setOnDismissListener(d -> {
            deck=null;
            if(getView()!=null) refreshList(false);
        });
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if(!revealed) {
                model.recordRead(deck.get(index));
                revealed=true;
            }
            else if(index+1<deck.size()) { index++; revealed=false; }
            else {dialog.dismiss();return;}
            drawCard(card);
        });
        drawCard(card);
    }

    private void drawCard(ScrollView card) {
        Entry e=deck.get(index);
        TextView counter=card.findViewById(R.id.cardIndex);
        counter.setVisibility(practicing ? View.VISIBLE : View.GONE);
        counter.setText(getString(R.string.word_card,index+1,deck.size()));
        card.<TextView>findViewById(R.id.cardWord).setText(e.word);
        card.<TextView>findViewById(R.id.cardReads).setText(readLabel(e));
        card.<TextView>findViewById(R.id.cardPart).setText(e.part);
        card.<TextView>findViewById(R.id.cardTopic).setText(group(e));
        card.findViewById(R.id.cardAnswer).setVisibility(revealed ? View.VISIBLE : View.GONE);
        card.<TextView>findViewById(R.id.cardMeaning).setText(e.meaning);
        card.<TextView>findViewById(R.id.cardSynonyms).setText(e.synonyms);
        card.<TextView>findViewById(R.id.cardExample).setText(e.example);
        CheckBox known=card.findViewById(R.id.cardKnown);
        known.setOnCheckedChangeListener(null);
        known.setChecked(model.known(e));
        known.setOnCheckedChangeListener((b,value) -> model.mark(e,value));
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setText(!revealed ? R.string.word_show :
                index+1==deck.size() ? R.string.word_done : R.string.word_next);
        card.scrollTo(0,0);
    }

    @Override public void onDestroyView() {
        if(dialog!=null) {
            dialog.setOnDismissListener(null);
            dialog.dismiss();
            dialog=null;
        }
        list=null;
        search=null;
        super.onDestroyView();
    }
}
