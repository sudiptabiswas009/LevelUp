package frontend.viewmodels;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Collections;
import java.util.Random;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class VocabularyViewModel extends AndroidViewModel {
    public static final class Entry {
        public final int set;
        public final String word, part, category, meaning, synonyms, example;
        private final String search;

        Entry(JSONObject row) throws JSONException {
            set=row.getInt("set");
            word=row.getString("word");
            part=row.getString("part");
            category=row.getString("category");
            meaning=row.getString("meaning");
            synonyms=row.getString("synonyms");
            example=row.getString("example");
            search=String.join(" ",word,meaning,synonyms,example).toLowerCase(Locale.ROOT);
        }
    }

    private final MutableLiveData<List<Entry>> library=new MutableLiveData<>();
    private final SharedPreferences prefs;
    private final Set<String> learned;
    public VocabularyViewModel(Application app) {
        super(app);
        prefs=app.getSharedPreferences("vocabulary",Context.MODE_PRIVATE);
        learned=new HashSet<>(prefs.getStringSet("learned",Set.of()));
        new Thread(() -> {
            try(InputStream input=app.getAssets().open("vocabulary.json")) {
                JSONArray rows=new JSONArray(new String(input.readAllBytes(),StandardCharsets.UTF_8));
                List<Entry> words=new ArrayList<>(rows.length());
                for(int i=0;i<rows.length();i++) words.add(new Entry(rows.getJSONObject(i)));
                library.postValue(words);
            } catch(IOException | JSONException e) {
                android.util.Log.e("Vocabulary","Could not read the word sets",e);
                library.postValue(List.of());
            }
        },"Vocabulary loader").start();
    }

    public LiveData<List<Entry>> library() { return library; }
    public int reads(Entry entry) { return prefs.getInt("reads."+entry.word,0); }

    // Called on the UI thread only for explicit opens and answer reveals.
    public void recordRead(Entry entry) {
        prefs.edit().putInt("reads."+entry.word,reads(entry)+1).apply();
    }

    public boolean known(Entry entry) { return learned.contains(entry.word); }
    public void mark(Entry entry,boolean value) {
        if(value) learned.add(entry.word);
        else learned.remove(entry.word);
        prefs.edit().putStringSet("learned",new HashSet<>(learned)).apply();
    }

    // Empty topic and set zero select the entire library.
    public List<Entry> filter(String query,int set,String topic,int status,long seed) {
        String term=query.strip().toLowerCase(Locale.ROOT);
        List<Entry> result=new ArrayList<>();
        List<Entry> words=library.getValue();
        if(words==null) return result;
        // Leave source order intact for set selectors and saved flashcard indices.
        List<Entry> shuffled=new ArrayList<>(words);
        Collections.shuffle(shuffled,new Random(seed));
        for(Entry e:shuffled) {
            if(set!=0 && e.set!=set || !topic.isEmpty() && !topic.equals(e.category)) continue;
            if(status==1 && known(e) || status==2 && !known(e)) continue;
            if(e.search.contains(term)) result.add(e);
        }
        return result;
    }
}
