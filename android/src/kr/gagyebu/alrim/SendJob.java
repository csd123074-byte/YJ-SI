package kr.gagyebu.alrim;

import android.app.job.JobParameters;
import android.app.job.JobService;

public class SendJob extends JobService {
    @Override public boolean onStartJob(final JobParameters p) {
        new Thread() { @Override public void run() { jobFinished(p, !Recorder.flush(getApplicationContext())); } }.start();
        return true;
    }
    @Override public boolean onStopJob(JobParameters p) { return true; }
}
